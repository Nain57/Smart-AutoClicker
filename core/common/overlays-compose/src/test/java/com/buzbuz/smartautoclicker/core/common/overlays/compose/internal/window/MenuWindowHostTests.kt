/*
 * Copyright (C) 2026 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Point
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager

import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.menu.MenuWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.menu.implementation.common.OverlayMenuPositionDataSource
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfig
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.MutableStateFlow

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class MenuWindowHostTests {

    /** As WindowManagerGlobal, updating a view that is not added throws. */
    private val addedViews: MutableList<View> = mutableListOf()
    /** The last position applied to the menu window by the WindowManager. */
    private var appliedPosition: Point? = null
    private val windowManager: WindowManager = mockk(relaxed = true) {
        every { addView(any(), any()) } answers {
            addedViews.add(firstArg())
            if (addedViews.size == MENU_WINDOW_ADD_INDEX + 1) appliedPosition = secondArg<ViewGroup.LayoutParams>().position()
        }
        every { updateViewLayout(any(), any()) } answers {
            val view = firstArg<View>()
            if (view !in addedViews) throw IllegalArgumentException("View=$view not attached to window manager")
            if (addedViews.indexOf(view) == MENU_WINDOW_ADD_INDEX) appliedPosition = secondArg<ViewGroup.LayoutParams>().position()
        }
        every { removeViewImmediate(any()) } answers {
            if (!addedViews.remove(firstArg<View>())) throw IllegalArgumentException("View not attached")
        }
    }

    private val context: Context = object : ContextWrapper(ApplicationProvider.getApplicationContext()) {
        override fun getSystemService(name: String): Any? =
            if (name == WINDOW_SERVICE) windowManager else super.getSystemService(name)
    }

    private var displayConfig: DisplayConfig = displayConfig(Configuration.ORIENTATION_PORTRAIT)
    private val orientationListeners: MutableSet<(Context) -> Unit> = mutableSetOf()
    private val displayConfigManager: DisplayConfigManager = mockk {
        every { displayConfig } answers { this@MenuWindowHostTests.displayConfig }
        every { addOrientationListener(any()) } answers { orientationListeners.add(firstArg()) }
        every { removeOrientationListener(any()) } answers { orientationListeners.remove(firstArg()) }
    }

    private lateinit var positionDataSource: OverlayMenuPositionDataSource
    private lateinit var host: MenuWindowHost

    @Before
    fun setUp() {
        positionDataSource = OverlayMenuPositionDataSource(ApplicationProvider.getApplicationContext())
        host = MenuWindowHost(
            context = context,
            backStack = OverlayBackStackImpl(ViewModelProvider.NewInstanceFactory()),
            content = {},
            displayConfigManager = displayConfigManager,
            positionDataSource = positionDataSource,
            displayOrientation = MutableStateFlow(Configuration.ORIENTATION_PORTRAIT),
        )
    }

    @After
    fun tearDown() {
        host.destroy(animate = false)
    }

    private fun displayConfig(orientation: Int): DisplayConfig =
        DisplayConfig(
            sizePx = if (orientation == Configuration.ORIENTATION_PORTRAIT) Point(1000, 2000) else Point(2000, 1000),
            orientation = orientation,
            safeInsetTopPx = 0,
            roundedCorners = emptyMap(),
        )

    private fun ViewGroup.LayoutParams.position(): Point {
        this as WindowManager.LayoutParams
        return Point(x, y)
    }

    private fun rotateTo(orientation: Int) {
        displayConfig = displayConfig(orientation)
        orientationListeners.toList().forEach { it(context) }
    }

    @Test
    fun `saved position is applied when the window is added`() {
        positionDataSource.saveMenuPosition(Point(100, 200), Configuration.ORIENTATION_PORTRAIT)

        assertTrue(host.create())

        assertEquals(Point(100, 200), appliedPosition)
    }

    @Test
    fun `move is kept inside the display`() {
        positionDataSource.saveMenuPosition(Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        host.create()

        host.moveBy(5_000, -500)

        assertEquals(Point(1000, 0), appliedPosition)
    }

    @Test
    fun `locked position replaces the user one until unlocked`() {
        positionDataSource.saveMenuPosition(Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        host.create()
        host.moveBy(10, 10)

        positionDataSource.lockPosition(Point(500, 600))
        assertTrue(host.isPositionLocked)
        assertEquals(Point(500, 600), appliedPosition)

        host.moveBy(10, 10)
        assertEquals("The window can't be moved while locked", Point(500, 600), appliedPosition)

        positionDataSource.unlockPosition()
        assertFalse(host.isPositionLocked)
        assertEquals("The user position is restored", Point(110, 210), appliedPosition)
    }

    @Test
    fun `position is saved per orientation`() {
        positionDataSource.saveMenuPosition(Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        positionDataSource.saveMenuPosition(Point(300, 400), Configuration.ORIENTATION_LANDSCAPE)
        host.create()
        host.moveBy(10, 10)

        rotateTo(Configuration.ORIENTATION_LANDSCAPE)
        assertEquals(Point(300, 400), appliedPosition)

        rotateTo(Configuration.ORIENTATION_PORTRAIT)
        assertEquals(Point(110, 210), appliedPosition)
    }

    @Test
    fun `position is saved when the window is removed`() {
        positionDataSource.saveMenuPosition(Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        host.create()
        host.moveBy(10, 10)

        host.destroy(animate = false)

        assertEquals(Point(110, 210), positionDataSource.loadMenuPosition(Configuration.ORIENTATION_PORTRAIT))
    }

    @Test
    fun `removed window no longer follows the position changes`() {
        host.create()
        host.destroy(animate = false)

        // Would throw if the removed window was updated
        positionDataSource.lockPosition(Point(500, 600))
        positionDataSource.unlockPosition()
        rotateTo(Configuration.ORIENTATION_LANDSCAPE)

        assertEquals(emptyList<View>(), addedViews)
        assertTrue(orientationListeners.isEmpty())
    }
}

/** The screen overlay window is added first, so it is below the menu one. */
private const val MENU_WINDOW_ADD_INDEX = 1
