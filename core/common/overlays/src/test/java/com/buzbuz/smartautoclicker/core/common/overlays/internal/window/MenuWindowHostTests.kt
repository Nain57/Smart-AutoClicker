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
package com.buzbuz.smartautoclicker.core.common.overlays.internal.window

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Point
import android.os.Build
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager

import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.menu.MenuWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.menu.OverlayMenuPositionDataSource
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDefaultPosition
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfig
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.display.config.DisplayInsets

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.MutableStateFlow

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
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

    private fun displayConfig(orientation: Int, safeInsets: DisplayInsets = DisplayInsets.NONE): DisplayConfig =
        DisplayConfig(
            sizePx = if (orientation == Configuration.ORIENTATION_PORTRAIT) Point(1000, 2000) else Point(2000, 1000),
            orientation = orientation,
            safeInsetTopPx = safeInsets.top,
            roundedCorners = emptyMap(),
            safeInsetsPx = safeInsets,
        )

    private fun ViewGroup.LayoutParams.position(): Point {
        this as WindowManager.LayoutParams
        return Point(x, y)
    }

    private fun rotateTo(orientation: Int, safeInsets: DisplayInsets = DisplayInsets.NONE) {
        displayConfig = displayConfig(orientation, safeInsets)
        orientationListeners.toList().forEach { it(context) }
    }

    private class TestMenu(
        override val menuPositionKey: String,
        override val defaultMenuPosition: MenuDefaultPosition = MenuDefaultPosition.Left,
        override val usesLegacyMenuPosition: Boolean = false,
    ) : MenuDestination

    private var lastEntryId: Long = 0

    private fun menuEntry(menu: MenuDestination): OverlayEntry =
        OverlayEntry(++lastEntryId, menu, isDisplayedOverPrevious = false, ViewModelProvider.NewInstanceFactory())

    /** Display a menu in the window, as MenuEntries does once its content is composed. */
    private fun display(menu: MenuDestination): OverlayEntry =
        menuEntry(menu).also(host::onMenuEntryComposed)

    /** Fade through to another menu, as MenuEntries does: the previous one leaves at the end of its exit animation. */
    private fun switchTo(previous: OverlayEntry, menu: MenuDestination): OverlayEntry =
        display(menu).also { host.onMenuEntryDisposed(previous) }

    private fun measureContent(size: IntSize) {
        host.onContentMeasured(size, isLookahead = true)
        host.onContentMeasured(size, isLookahead = false)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `saved position is applied when the menu is displayed`() {
        positionDataSource.saveMenuPosition(MENU_A.menuPositionKey, Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        assertTrue(host.create())

        display(MENU_A)

        assertEquals(Point(100, 200), appliedPosition)
    }

    @Test
    fun `move is kept inside the display`() {
        positionDataSource.saveMenuPosition(MENU_A.menuPositionKey, Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        host.create()
        display(MENU_A)

        host.moveBy(5_000, -500)

        assertEquals(Point(1000, 0), appliedPosition)
    }

    @Test
    fun `locked position replaces the user one until unlocked`() {
        positionDataSource.saveMenuPosition(MENU_A.menuPositionKey, Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        host.create()
        display(MENU_A)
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
        positionDataSource.saveMenuPosition(MENU_A.menuPositionKey, Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        positionDataSource.saveMenuPosition(MENU_A.menuPositionKey, Point(300, 400), Configuration.ORIENTATION_LANDSCAPE)
        host.create()
        display(MENU_A)
        host.moveBy(10, 10)

        rotateTo(Configuration.ORIENTATION_LANDSCAPE)
        assertEquals(Point(300, 400), appliedPosition)

        rotateTo(Configuration.ORIENTATION_PORTRAIT)
        assertEquals(Point(110, 210), appliedPosition)
    }

    @Test
    fun `position is saved when the window is removed`() {
        positionDataSource.saveMenuPosition(MENU_A.menuPositionKey, Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        host.create()
        display(MENU_A)
        host.moveBy(10, 10)

        host.destroy(animate = false)

        assertEquals(
            Point(110, 210),
            positionDataSource.loadMenuPosition(MENU_A.menuPositionKey, Configuration.ORIENTATION_PORTRAIT),
        )
    }

    @Test
    fun `each menu has its own position`() {
        positionDataSource.saveMenuPosition(MENU_A.menuPositionKey, Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        host.create()
        measureContent(IntSize(100, 50))
        val entryA = display(MENU_A)
        host.moveBy(10, 10)

        val entryB = switchTo(entryA, MENU_B)
        assertEquals("Default position of B", Point(0, 950), appliedPosition)
        host.moveBy(50, -50)
        assertEquals(Point(50, 900), appliedPosition)

        switchTo(entryB, MENU_A)
        assertEquals(Point(110, 210), appliedPosition)
        assertEquals(
            Point(50, 900),
            positionDataSource.loadMenuPosition(MENU_B.menuPositionKey, Configuration.ORIENTATION_PORTRAIT),
        )
    }

    @Test
    fun `position of the previous menu is kept until it has exited`() {
        positionDataSource.saveMenuPosition(MENU_A.menuPositionKey, Point(100, 200), Configuration.ORIENTATION_PORTRAIT)
        positionDataSource.saveMenuPosition(MENU_B.menuPositionKey, Point(300, 400), Configuration.ORIENTATION_PORTRAIT)
        host.create()
        val entryA = display(MENU_A)

        display(MENU_B)
        assertEquals(Point(100, 200), appliedPosition)

        host.onMenuEntryDisposed(entryA)
        assertEquals(Point(300, 400), appliedPosition)
    }

    @Test
    fun `default position is not saved`() {
        host.create()
        measureContent(IntSize(100, 50))
        display(MENU_B)

        host.destroy(animate = false)

        assertNull(positionDataSource.loadMenuPosition(MENU_B.menuPositionKey, Configuration.ORIENTATION_PORTRAIT))
    }

    @Test
    fun `default position follows the menu size`() {
        host.create()
        measureContent(IntSize(100, 50))
        display(MENU_B)
        assertEquals(Point(0, 950), appliedPosition)

        measureContent(IntSize(200, 100))

        assertEquals(Point(0, 900), appliedPosition)
    }

    @Test
    fun `right in landscape default position`() {
        val menu = TestMenu("Brief", defaultMenuPosition = MenuDefaultPosition.RightInLandscape)
        host.create()
        measureContent(IntSize(100, 50))
        display(menu)
        assertEquals("Left in portrait", Point(0, 950), appliedPosition)

        rotateTo(Configuration.ORIENTATION_LANDSCAPE)

        assertEquals("Against the right edge, vertically centered", Point(1900, 475), appliedPosition)
    }

    @Test
    fun `default position avoids the insets`() {
        val menu = TestMenu("Brief", defaultMenuPosition = MenuDefaultPosition.RightInLandscape)
        displayConfig = displayConfig(Configuration.ORIENTATION_PORTRAIT, DisplayInsets(30, 100, 40, 200))
        host.create()
        measureContent(IntSize(100, 50))
        display(menu)
        assertEquals("Safe area center is 950", Point(30, 900), appliedPosition)

        rotateTo(Configuration.ORIENTATION_LANDSCAPE, DisplayInsets(left = 0, top = 50, right = 120, bottom = 0))

        assertEquals("Safe area center is 525", Point(1780, 500), appliedPosition)
    }

    @Test
    fun `default position is kept in the safe area`() {
        displayConfig = displayConfig(Configuration.ORIENTATION_PORTRAIT, DisplayInsets(0, 100, 0, 0))
        host.create()
        measureContent(IntSize(100, 1500))

        display(MENU_B)

        assertEquals(Point(0, 100), appliedPosition)
    }

    @Test
    fun `legacy position is used until the menu has its own`() {
        val legacyMenu = TestMenu("Main", usesLegacyMenuPosition = true)
        mockSavedLegacyPortraitPosition(Point(100, 200))
        host.create()
        measureContent(IntSize(100, 50))

        val legacyEntry = display(legacyMenu)
        assertEquals(Point(100, 200), appliedPosition)
        host.moveBy(10, 10)

        switchTo(legacyEntry, MENU_B)
        assertEquals("The legacy position is not used by the other menus", Point(0, 950), appliedPosition)
        assertEquals(
            Point(110, 210),
            positionDataSource.loadMenuPosition(legacyMenu.menuPositionKey, Configuration.ORIENTATION_PORTRAIT),
        )
    }

    @Test
    fun `removed window no longer follows the position changes`() {
        host.create()
        display(MENU_A)
        host.destroy(animate = false)

        // Would throw if the removed window was updated
        positionDataSource.lockPosition(Point(500, 600))
        positionDataSource.unlockPosition()
        rotateTo(Configuration.ORIENTATION_LANDSCAPE)

        assertEquals(emptyList<View>(), addedViews)
        assertTrue(orientationListeners.isEmpty())
    }

    private fun mockSavedLegacyPortraitPosition(position: Point) {
        context.getSharedPreferences(OverlayMenuPositionDataSource.PREFERENCE_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(OverlayMenuPositionDataSource.PREFERENCE_LEGACY_MENU_X_PORTRAIT_KEY, position.x)
            .putInt(OverlayMenuPositionDataSource.PREFERENCE_LEGACY_MENU_Y_PORTRAIT_KEY, position.y)
            .commit()
    }

    private companion object {
        val MENU_A = TestMenu("A")
        val MENU_B = TestMenu("B")
    }
}

/** The screen overlay window is added first, so it is below the menu one. */
private const val MENU_WINDOW_ADD_INDEX = 1
