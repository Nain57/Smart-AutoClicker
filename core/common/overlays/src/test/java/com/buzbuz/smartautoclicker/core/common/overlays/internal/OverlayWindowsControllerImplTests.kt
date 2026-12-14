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
package com.buzbuz.smartautoclicker.core.common.overlays.internal

import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Looper
import android.view.View
import android.view.WindowManager

import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.FullscreenDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.internal.keyguard.KeyguardStateDataSource
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.menu.OverlayMenuPositionDataSource
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository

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

import java.io.PrintWriter
import java.io.StringWriter

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class OverlayWindowsControllerImplTests {

    private data object MainMenu : MenuDestination { override val menuPositionKey: String = "MainMenu" }
    private data object EventDialog : DialogDestination
    private data object ClickDialog : DialogDestination
    private data object Tutorial : FullscreenDestination

    /**
     * The WindowManager of an accessibility service being unbound: adding a window throws once [allowedAdds] calls to
     * addView are made.
     */
    private var allowedAdds: Int = Int.MAX_VALUE
    private var addAttempts: Int = 0
    private val addedViews: MutableList<View> = mutableListOf()
    private val windowManager: WindowManager = mockk(relaxed = true) {
        every { addView(any(), any()) } answers {
            if (addAttempts++ >= allowedAdds) throw WindowManager.BadTokenException("Service is unbound")
            addedViews.add(firstArg())
        }
        every { removeViewImmediate(any()) } answers {
            if (!addedViews.remove(firstArg<View>())) throw IllegalArgumentException("View not attached")
        }
        every { updateViewLayout(any(), any()) } answers {
            if (firstArg<View>() !in addedViews) throw IllegalArgumentException("View not attached")
        }
    }

    private val serviceContext: Context = object : ContextWrapper(ApplicationProvider.getApplicationContext()) {
        override fun getSystemService(name: String): Any? =
            if (name == WINDOW_SERVICE) windowManager else super.getSystemService(name)
    }

    private val keyguardVisibleFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val showOnLockScreenFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private lateinit var backStack: OverlayBackStackImpl
    private lateinit var controller: OverlayWindowsControllerImpl

    @Before
    fun setUp() {
        backStack = OverlayBackStackImpl(ViewModelProvider.NewInstanceFactory())
        controller = OverlayWindowsControllerImpl(
            backStack = backStack,
            displayConfigManager = mockk(relaxed = true),
            menuPositionDataSource = mockk<OverlayMenuPositionDataSource>(relaxed = true) {
                every { loadMenuPosition(any(), any(), any()) } returns null
            },
            keyguardStateDataSource = mockk<KeyguardStateDataSource> {
                every { isKeyguardVisibleFlow } returns keyguardVisibleFlow
            },
            settingsRepository = mockk<SettingsRepository> {
                every { showOnLockScreenFlow } returns this@OverlayWindowsControllerImplTests.showOnLockScreenFlow
            },
            entries = emptySet(),
        )
        controller.start(serviceContext)
    }

    @After
    fun tearDown() {
        controller.stop()
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun isAnyWindowShown(): Boolean =
        addedViews.any { it.visibility == View.VISIBLE }

    private fun destinations(): List<OverlayDestination> =
        backStack.entries.value.map(OverlayEntry::destination)

    @Test
    fun `menu window add failure pops the menu and the entries over it`() {
        allowedAdds = 0

        backStack.push(MainMenu)
        backStack.push(EventDialog)
        idle()

        assertEquals(emptyList<OverlayDestination>(), destinations())
        // The dialog window is never added for the popped dialog
        assertEquals(1, addAttempts)
    }

    @Test
    fun `menu window add failure removes its screen overlay window`() {
        // The screen overlay window is added before the menu window
        allowedAdds = 1

        backStack.push(MainMenu)
        idle()

        assertEquals(emptyList<OverlayDestination>(), destinations())
        assertEquals(emptyList<View>(), addedViews)
    }

    @Test
    fun `dialog window add failure pops the displayed dialogs and keeps the menu`() {
        backStack.push(MainMenu)
        idle()
        allowedAdds = addAttempts

        backStack.push(EventDialog)
        backStack.push(ClickDialog, displayOverCurrent = true)
        idle()

        assertEquals(listOf(MainMenu), destinations())
        assertEquals(2, addedViews.size)
    }

    @Test
    fun `fullscreen window add failure removes the fullscreen entry`() {
        backStack.push(MainMenu)
        idle()
        allowedAdds = addAttempts

        backStack.setFullscreen(Tutorial)
        idle()

        assertNull(backStack.fullscreen.value)
        assertEquals(listOf(MainMenu), destinations())
    }

    @Test
    fun `fullscreen window failing to be brought to front removes the fullscreen entry`() {
        backStack.setFullscreen(Tutorial)
        idle()
        // Menu and screen overlay windows are added, then the fullscreen window is removed and fails to be added again
        allowedAdds = addAttempts + 2

        backStack.push(MainMenu)
        idle()

        assertNull(backStack.fullscreen.value)
        assertEquals(listOf(MainMenu), destinations())
        assertEquals(2, addedViews.size)
    }

    @Test
    fun `window is added again once possible`() {
        allowedAdds = 0
        backStack.push(MainMenu)
        idle()
        allowedAdds = Int.MAX_VALUE

        backStack.push(MainMenu)
        idle()

        assertEquals(listOf(MainMenu), destinations())
        assertEquals(2, addedViews.size)
    }

    @Test
    fun `stop removes the windows`() {
        backStack.push(MainMenu)
        backStack.setFullscreen(Tutorial)
        idle()

        controller.stop()

        assertEquals(emptyList<View>(), addedViews)
    }

    @Test
    fun `keyguard visible hides the windows`() {
        backStack.push(MainMenu)
        idle()

        keyguardVisibleFlow.value = true
        idle()

        assertFalse(isAnyWindowShown())
        assertEquals(listOf(MainMenu), destinations())
    }

    @Test
    fun `keyguard already visible keeps new windows hidden`() {
        keyguardVisibleFlow.value = true

        backStack.push(MainMenu)
        backStack.setFullscreen(Tutorial)
        idle()

        assertFalse(isAnyWindowShown())
    }

    @Test
    fun `keyguard dismissed shows the windows again`() {
        backStack.push(MainMenu)
        keyguardVisibleFlow.value = true
        idle()

        keyguardVisibleFlow.value = false
        idle()

        assertTrue(isAnyWindowShown())
    }

    @Test
    fun `keyguard visible with show on lock screen enabled keeps the windows shown`() {
        showOnLockScreenFlow.value = true
        backStack.push(MainMenu)
        idle()

        keyguardVisibleFlow.value = true
        idle()

        assertTrue(isAnyWindowShown())
    }

    @Test
    fun `show on lock screen disabled while keyguard visible hides the windows`() {
        showOnLockScreenFlow.value = true
        keyguardVisibleFlow.value = true
        backStack.push(MainMenu)
        idle()

        showOnLockScreenFlow.value = false
        idle()

        assertFalse(isAnyWindowShown())
    }

    @Test
    fun `resuming suspension while keyguard visible keeps the windows hidden`() {
        backStack.push(MainMenu)
        controller.setSuspended(true)
        keyguardVisibleFlow.value = true
        idle()

        controller.setSuspended(false)
        idle()

        assertFalse(isAnyWindowShown())
    }

    @Test
    fun `suspension hides the windows without changing the back stack`() {
        backStack.push(MainMenu)
        idle()

        controller.setSuspended(true)
        idle()
        assertTrue(controller.isSuspended.value)
        assertFalse(isAnyWindowShown())
        assertEquals(listOf(MainMenu), destinations())

        controller.setSuspended(false)
        idle()
        assertTrue(isAnyWindowShown())
    }

    @Test
    fun `suspension keeps the fullscreen window shown`() {
        backStack.push(MainMenu)
        controller.setSuspended(true)
        idle()

        backStack.setFullscreen(Tutorial)
        idle()

        val fullscreenWindow = addedViews.last()
        assertEquals(listOf(fullscreenWindow), addedViews.filter { it.visibility == View.VISIBLE })
    }

    @Test
    fun `stop resets the suspension`() {
        controller.setSuspended(true)

        controller.stop()

        assertFalse(controller.isSuspended.value)
    }

    @Test
    fun `starting twice adds the windows once`() {
        controller.start(serviceContext)

        backStack.push(MainMenu)
        idle()

        // Screen overlay and menu windows
        assertEquals(2, addedViews.size)
    }

    @Test
    fun `menu window is hidden while a dialog is on top`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        idle()

        // Screen overlay, menu and dialog windows, in their add order
        assertEquals(listOf(View.GONE, View.GONE, View.VISIBLE), addedViews.map(View::getVisibility))
    }

    @Test
    fun `dialog window is removed once its last dialog is popped`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        idle()

        backStack.pop()
        idle()

        assertEquals(2, addedViews.size)
        assertTrue(isAnyWindowShown())
    }

    @Test
    fun `dump lists the controller state, the back stack and the windows`() {
        backStack.push(MainMenu)
        idle()

        val output = StringWriter().also { controller.dump(PrintWriter(it), "") }.toString()

        assertTrue(output, "* OverlayWindowsController:" in output)
        assertTrue(output, "isStarted=true" in output)
        assertTrue(output, "* OverlayBackStack:" in output)
        assertTrue(output, "* MenuWindowHost:" in output)
        assertTrue(output, "* ScreenOverlayWindow:" in output)
        assertTrue(output, "* DialogWindowHost: none" in output)
    }
}
