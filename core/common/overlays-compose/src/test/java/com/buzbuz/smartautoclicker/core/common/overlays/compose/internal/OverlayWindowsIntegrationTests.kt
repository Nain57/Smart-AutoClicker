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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.OverlayKeyEventHandler
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.ScreenOverlay
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.alert.AlertDialogEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.AlertDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.AlertDialogButton
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.AlertDialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.FullscreenDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntriesBuilder
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.entry
import com.buzbuz.smartautoclicker.core.common.overlays.manager.KeyguardStateDataSource
import com.buzbuz.smartautoclicker.core.common.overlays.menu.implementation.common.OverlayMenuPositionDataSource
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository

import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk

import kotlinx.coroutines.flow.MutableStateFlow

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowLog

import java.time.Duration

/**
 * The windows with their compositions: the WindowManager is the Robolectric one, so the windows are attached, laid out
 * and composed on each frame of the main looper.
 *
 * The Choreographer must be paused before Compose first uses it: Compose keeps it for the thread, across the tests of
 * a Robolectric sandbox. The sdk is not the one of the other tests of the module, to get a sandbox of its own.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU])
class OverlayWindowsIntegrationTests {

    private data object MainMenu : MenuDestination
    private data object SelectorMenu : MenuDestination
    private data object EventDialog : DialogDestination
    private data object ClickDialog : DialogDestination
    private data object WarningAlert : AlertDestination
    private data object Tutorial : FullscreenDestination

    class TestViewModel : ViewModel() {
        var isCleared: Boolean = false
            private set

        override fun onCleared() {
            isCleared = true
        }
    }

    /** The destinations currently composed, in their composition order. */
    private val composed: MutableList<OverlayDestination> = mutableListOf()
    private val viewModels: MutableMap<OverlayDestination, TestViewModel> = mutableMapOf()

    private var isDialogBackHandlerEnabled: Boolean = false
    private var dialogBackHandled: Int = 0
    private val menuKeyEvents: MutableList<KeyEvent> = mutableListOf()
    private var isScreenOverlayVisible: Boolean = true
    /** The animation duration scale of the last composed entry, null until composed. */
    private var compositionDurationScale: Float? = null

    private val addedViews: MutableList<View> = mutableListOf()
    private val frameCanvas: Canvas = Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
    private lateinit var windowManager: WindowManager

    private val keyguardVisibleFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private lateinit var backStack: OverlayBackStackImpl
    private lateinit var controller: OverlayWindowsControllerImpl

    @Before
    fun setUp() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        // Frames follow the clock advanced by the tests, instead of being run back to back: animations take their time
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(FRAME_MS))
        windowManager = spyk(appContext.getSystemService(WindowManager::class.java)) {
            every { addView(any(), any()) } answers {
                callOriginal()
                addedViews.add(firstArg())
            }
            every { removeViewImmediate(any()) } answers {
                callOriginal()
                addedViews.remove(firstArg<View>())
            }
        }
        val serviceContext = object : ContextWrapper(appContext) {
            override fun getSystemService(name: String): Any? =
                if (name == WINDOW_SERVICE) windowManager else super.getSystemService(name)
        }

        backStack = OverlayBackStackImpl(ViewModelProvider.NewInstanceFactory())
        controller = OverlayWindowsControllerImpl(
            backStack = backStack,
            displayConfigManager = mockk(relaxed = true),
            menuPositionDataSource = mockk<OverlayMenuPositionDataSource>(relaxed = true) {
                every { loadMenuPosition(any()) } returns null
            },
            keyguardStateDataSource = mockk<KeyguardStateDataSource> {
                every { isKeyguardVisibleFlow } returns keyguardVisibleFlow
            },
            settingsRepository = mockk<SettingsRepository> {
                every { showOnLockScreenFlow } returns MutableStateFlow(false)
            },
            entries = setOf(TestEntries(), AlertDialogEntries(backStack)),
        )
        controller.start(serviceContext)
    }

    @After
    fun tearDown() {
        controller.stop()
        advanceBy(ANIMATIONS_MS)
    }

    private inner class TestEntries : OverlayEntries {
        override fun OverlayEntriesBuilder.register() {
            entry<MainMenu> { destination ->
                TestContent(destination)
                OverlayKeyEventHandler { event ->
                    menuKeyEvents.add(event)
                    event.keyCode == KeyEvent.KEYCODE_VOLUME_UP
                }
            }
            entry<SelectorMenu> { destination ->
                TestContent(destination)
                ScreenOverlay(visible = isScreenOverlayVisible) {
                    Box(modifier = Modifier.size(10.dp))
                }
            }
            entry<EventDialog> { destination ->
                TestContent(destination)
                BackHandler(enabled = isDialogBackHandlerEnabled) { dialogBackHandled++ }
            }
            entry<ClickDialog> { TestContent(it) }
            entry<WarningAlert> { TestContent(it) }
            entry<Tutorial> { TestContent(it) }
        }
    }

    @Composable
    private fun TestContent(destination: OverlayDestination) {
        val viewModel = viewModel<TestViewModel>()
        LaunchedEffect(Unit) {
            compositionDurationScale = coroutineContext[MotionDurationScale]?.scaleFactor
        }
        DisposableEffect(destination) {
            composed.add(destination)
            viewModels[destination] = viewModel
            onDispose { composed.remove(destination) }
        }
        Box(modifier = Modifier.size(48.dp))
    }

    /** Frame by frame: idling for a duration jumps the clock at once, running a single frame. */
    private fun advanceBy(ms: Long) {
        val looper = shadowOf(Looper.getMainLooper())
        repeat((ms / FRAME_MS).toInt()) {
            looper.idleFor(Duration.ofMillis(FRAME_MS))
            drawShownWindows()
        }
        looper.idle()
    }

    /**
     * Robolectric never draws the windows. Compose measures again the content of a window that keeps its size only when
     * it is drawn: without it, the content of a SubcomposeLayout (as BoxWithConstraints) is never composed.
     */
    private fun drawShownWindows() {
        addedViews
            .filter { it.visibility == View.VISIBLE && it.isLaidOut }
            .forEach { it.draw(frameCanvas) }
    }

    private fun entry(destination: OverlayDestination): OverlayEntry =
        backStack.entries.value.last { it.destination == destination }

    private fun OverlayEntry.state(): Lifecycle.State =
        lifecycle.currentState

    private fun keyPress(keyCode: Int): Boolean {
        val down = controller.onKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        val up = controller.onKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        assertEquals("A key press must be consumed as a whole", down, up)
        return down
    }

    @Test
    fun `pushed menu is started during its show animation and resumed once shown`() {
        backStack.push(MainMenu)
        val menu = entry(MainMenu)
        advanceBy(FIRST_FRAMES_MS)

        assertEquals(listOf<OverlayDestination>(MainMenu), composed)
        assertEquals(Lifecycle.State.STARTED, menu.state())

        advanceBy(ANIMATIONS_MS)
        assertEquals(Lifecycle.State.RESUMED, menu.state())
    }

    @Test
    fun `dialog over the menu hides it, keeping its entry and ViewModels`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)
        val menu = entry(MainMenu)
        val menuViewModel = viewModels.getValue(MainMenu)

        backStack.push(EventDialog)
        assertEquals("The covered entry must leave RESUMED right away", Lifecycle.State.STARTED, menu.state())
        advanceBy(ANIMATIONS_MS)

        assertEquals(listOf<OverlayDestination>(EventDialog), composed)
        assertEquals(Lifecycle.State.CREATED, menu.state())
        assertEquals(Lifecycle.State.RESUMED, entry(EventDialog).state())
        assertFalse(menuViewModel.isCleared)
    }

    @Test
    fun `back from the dialog shows the menu again with the same ViewModels`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)
        val menuViewModel = viewModels.getValue(MainMenu)
        backStack.push(EventDialog)
        advanceBy(ANIMATIONS_MS)

        backStack.pop()
        advanceBy(ANIMATIONS_MS)

        assertEquals(listOf<OverlayDestination>(MainMenu), composed)
        assertEquals(Lifecycle.State.RESUMED, entry(MainMenu).state())
        assertSame(menuViewModel, viewModels.getValue(MainMenu))
    }

    @Test
    fun `popped dialog keeps its ViewModels until the end of its exit animation`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        advanceBy(ANIMATIONS_MS)
        val dialog = entry(EventDialog)
        val dialogViewModel = viewModels.getValue(EventDialog)

        // Checked before any frame: under Robolectric, exit animations complete on their first frames
        backStack.pop()
        assertEquals("The popped entry must leave RESUMED right away", Lifecycle.State.STARTED, dialog.state())
        assertTrue(EventDialog in composed)
        assertFalse(dialogViewModel.isCleared)

        advanceBy(ANIMATIONS_MS)
        assertFalse(EventDialog in composed)
        assertEquals(Lifecycle.State.DESTROYED, dialog.state())
        assertTrue(dialogViewModel.isCleared)
    }

    @Test
    fun `dialog displayed over the previous one keeps it composed but not resumed`() {
        backStack.push(EventDialog)
        advanceBy(ANIMATIONS_MS)

        backStack.push(ClickDialog, displayOverCurrent = true)
        advanceBy(ANIMATIONS_MS)

        assertEquals(listOf<OverlayDestination>(EventDialog, ClickDialog), composed)
        assertEquals(Lifecycle.State.STARTED, entry(EventDialog).state())
        assertEquals(Lifecycle.State.RESUMED, entry(ClickDialog).state())
    }

    @Test
    fun `dialog hiding the previous one removes it from the composition`() {
        backStack.push(EventDialog)
        advanceBy(ANIMATIONS_MS)

        backStack.push(ClickDialog)
        advanceBy(ANIMATIONS_MS)

        assertEquals(listOf<OverlayDestination>(ClickDialog), composed)
        assertEquals(Lifecycle.State.CREATED, entry(EventDialog).state())
        assertEquals(Lifecycle.State.RESUMED, entry(ClickDialog).state())
    }

    @Test
    fun `replaced menu is destroyed once faded out`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)
        val replaced = entry(MainMenu)

        backStack.replaceTop(SelectorMenu)
        advanceBy(ANIMATIONS_MS)

        assertEquals(listOf<OverlayDestination>(SelectorMenu), composed)
        assertEquals(Lifecycle.State.DESTROYED, replaced.state())
        assertEquals(Lifecycle.State.RESUMED, entry(SelectorMenu).state())
    }

    @Test
    fun `fullscreen entry is resumed with the top of the back stack`() {
        backStack.push(MainMenu)
        backStack.setFullscreen(Tutorial)
        advanceBy(ANIMATIONS_MS)

        assertEquals(Lifecycle.State.RESUMED, entry(MainMenu).state())
        assertEquals(Lifecycle.State.RESUMED, backStack.fullscreen.value?.state())
        // Fullscreen window is kept over the menu and its screen overlay windows
        assertEquals(3, addedViews.size)
    }

    @Test
    fun `removed fullscreen entry is destroyed once faded out`() {
        backStack.push(MainMenu)
        backStack.setFullscreen(Tutorial)
        advanceBy(ANIMATIONS_MS)
        val tutorial = checkNotNull(backStack.fullscreen.value)

        backStack.removeFullscreen()
        advanceBy(ANIMATIONS_MS)

        assertEquals(Lifecycle.State.DESTROYED, tutorial.state())
        assertEquals(listOf<OverlayDestination>(MainMenu), composed)
        assertEquals(Lifecycle.State.RESUMED, entry(MainMenu).state())
    }

    @Test
    fun `suspended windows are not composed, and restored with the same entries`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)
        val menu = entry(MainMenu)
        val menuViewModel = viewModels.getValue(MainMenu)

        controller.setSuspended(true)
        advanceBy(ANIMATIONS_MS)
        assertEquals(emptyList<OverlayDestination>(), composed)
        assertEquals(Lifecycle.State.CREATED, menu.state())

        controller.setSuspended(false)
        advanceBy(ANIMATIONS_MS)
        assertEquals(listOf<OverlayDestination>(MainMenu), composed)
        assertEquals(Lifecycle.State.RESUMED, menu.state())
        assertSame(menuViewModel, viewModels.getValue(MainMenu))
    }

    @Test
    fun `keyguard pauses the entries until dismissed`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)

        keyguardVisibleFlow.value = true
        advanceBy(ANIMATIONS_MS)
        assertNotEquals(Lifecycle.State.RESUMED, entry(MainMenu).state())

        keyguardVisibleFlow.value = false
        advanceBy(ANIMATIONS_MS)
        assertEquals(Lifecycle.State.RESUMED, entry(MainMenu).state())
    }

    @Test
    fun `stop removes the windows still animating their exit`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)
        val menu = entry(MainMenu)

        // Stopped before any frame: under Robolectric, exit animations complete on their first frames
        backStack.clear()
        assertTrue("The menu window must still be animating", addedViews.isNotEmpty())

        controller.stop()

        assertEquals(emptyList<View>(), addedViews)
        assertEquals(Lifecycle.State.DESTROYED, menu.state())
    }

    @Test
    fun `stop and start again recreates the windows of the back stack`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)
        val menu = entry(MainMenu)

        controller.stop()
        assertEquals(Lifecycle.State.CREATED, menu.state())
        controller.start(ApplicationProvider.getApplicationContext())
        advanceBy(ANIMATIONS_MS)

        assertEquals(listOf<OverlayDestination>(MainMenu), composed)
        assertEquals(Lifecycle.State.RESUMED, menu.state())
    }

    @Test
    fun `back key pops the dialog without BackHandler`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        advanceBy(ANIMATIONS_MS)

        assertTrue(keyPress(KeyEvent.KEYCODE_BACK))

        assertEquals(listOf<OverlayDestination>(MainMenu), backStack.entries.value.map(OverlayEntry::destination))
    }

    @Test
    fun `back key is given to the BackHandler of the dialog`() {
        isDialogBackHandlerEnabled = true
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        advanceBy(ANIMATIONS_MS)

        assertTrue(keyPress(KeyEvent.KEYCODE_BACK))

        assertEquals(1, dialogBackHandled)
        assertEquals(
            listOf<OverlayDestination>(MainMenu, EventDialog),
            backStack.entries.value.map(OverlayEntry::destination),
        )
    }

    @Test
    fun `alert pushed hiding the dialog is displayed over it`() {
        backStack.push(EventDialog)
        advanceBy(ANIMATIONS_MS)

        backStack.push(WarningAlert)
        advanceBy(ANIMATIONS_MS)

        assertEquals(listOf<OverlayDestination>(EventDialog, WarningAlert), composed)
        assertEquals(Lifecycle.State.STARTED, entry(EventDialog).state())
        assertEquals(Lifecycle.State.RESUMED, entry(WarningAlert).state())
    }

    @Test
    fun `back key closes the alert dialog with the dismiss button action`() {
        var dismissCount = 0
        backStack.push(EventDialog)
        backStack.push(
            AlertDialogDestination(
                title = android.R.string.dialog_alert_title,
                message = android.R.string.unknownName,
                confirmButton = AlertDialogButton(android.R.string.ok),
                dismissButton = AlertDialogButton(android.R.string.cancel) { dismissCount++ },
            )
        )
        advanceBy(ANIMATIONS_MS)

        assertTrue(keyPress(KeyEvent.KEYCODE_BACK))

        assertEquals(1, dismissCount)
        assertEquals(listOf<OverlayDestination>(EventDialog), backStack.entries.value.map(OverlayEntry::destination))
    }

    @Test
    fun `back action of the alert dialog can navigate`() {
        backStack.push(EventDialog)
        backStack.push(
            AlertDialogDestination(
                title = android.R.string.dialog_alert_title,
                message = android.R.string.unknownName,
                confirmButton = AlertDialogButton(android.R.string.ok),
                onBack = { backStack.push(ClickDialog) },
            )
        )
        advanceBy(ANIMATIONS_MS)

        assertTrue(keyPress(KeyEvent.KEYCODE_BACK))

        assertEquals(
            listOf<OverlayDestination>(EventDialog, ClickDialog),
            backStack.entries.value.map(OverlayEntry::destination),
        )
    }

    @Test
    fun `back key received during the dialog show animation is dropped`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)
        backStack.push(EventDialog)
        advanceBy(FIRST_FRAMES_MS)

        assertTrue(keyPress(KeyEvent.KEYCODE_BACK))

        assertEquals(
            listOf<OverlayDestination>(MainMenu, EventDialog),
            backStack.entries.value.map(OverlayEntry::destination),
        )
    }

    @Test
    fun `back key goes to the application below a menu`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)

        assertFalse(keyPress(KeyEvent.KEYCODE_BACK))
        assertEquals(listOf<OverlayDestination>(MainMenu), backStack.entries.value.map(OverlayEntry::destination))
    }

    @Test
    fun `key event handler of the resumed entry receives the whole key press`() {
        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)

        assertTrue(keyPress(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(2, menuKeyEvents.size)

        assertFalse(keyPress(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertEquals("A not consumed key press only gives its down event", 3, menuKeyEvents.size)
    }

    @Test
    fun `key event handler of a covered entry receives nothing`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        advanceBy(ANIMATIONS_MS)

        assertFalse(keyPress(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(emptyList<KeyEvent>(), menuKeyEvents)
    }

    @Test
    fun `screen overlay window is shown with a visible layer`() {
        backStack.push(SelectorMenu)
        advanceBy(ANIMATIONS_MS)

        // The screen overlay window is added before the menu one
        assertEquals(View.VISIBLE, addedViews.first().visibility)
    }

    @Test
    fun `screen overlay window is hidden without visible layer`() {
        isScreenOverlayVisible = false
        backStack.push(SelectorMenu)
        advanceBy(ANIMATIONS_MS)

        assertEquals(View.GONE, addedViews.first().visibility)
    }

    @Test
    fun `screen overlay window is hidden once its menu is replaced`() {
        backStack.push(SelectorMenu)
        advanceBy(ANIMATIONS_MS)

        backStack.replaceTop(MainMenu)
        advanceBy(ANIMATIONS_MS)

        assertEquals(View.GONE, addedViews.first().visibility)
    }

    @Test
    fun `back stack changes and entry lifecycles are logged`() {
        ShadowLog.clear()

        backStack.push(MainMenu)
        advanceBy(ANIMATIONS_MS)
        backStack.pop()
        advanceBy(ANIMATIONS_MS)

        val backStackLogs = ShadowLog.getLogsForTag("OverlayBackStack").map { it.msg }
        assertTrue(backStackLogs.any { it.startsWith("push:") })
        assertTrue(backStackLogs.any { it.startsWith("pop:") })

        val entryLogs = ShadowLog.getLogsForTag("OverlayEntry").filter { it.type == Log.DEBUG }.map { it.msg }
        assertTrue(entryLogs.any { it.endsWith("-> RESUMED") })
        assertTrue(entryLogs.any { it.endsWith("-> DESTROYED") })

        val windowLogs = ShadowLog.getLogsForTag("OverlayWindowHost").map { it.msg }
        assertTrue(windowLogs.any { it.endsWith("window added") })
        assertTrue(windowLogs.any { it.endsWith("window removed") })
    }

    /**
     * As with the developer option "Animator duration scale" set to off. Must be called before the first window is
     * created: Compose reads it once for the windows.
     */
    private fun disableAnimations() {
        Settings.Global.putFloat(
            ApplicationProvider.getApplicationContext<Context>().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
    }

    /** Shorter than any animation: the states can only be reached if the animations are skipped. */
    private fun advanceWithoutAnimations() {
        advanceBy(NO_ANIMATIONS_MS)
        assertEquals("Animations must be disabled for the composition", 0f, compositionDurationScale)
    }

    @Test
    fun `without animations, pushed entries are resumed`() {
        disableAnimations()

        backStack.push(MainMenu)
        advanceWithoutAnimations()
        assertEquals(Lifecycle.State.RESUMED, entry(MainMenu).state())

        backStack.push(EventDialog)
        advanceWithoutAnimations()
        assertEquals(listOf<OverlayDestination>(EventDialog), composed)
        assertEquals(Lifecycle.State.CREATED, entry(MainMenu).state())
        assertEquals(Lifecycle.State.RESUMED, entry(EventDialog).state())
    }

    @Test
    fun `without animations, popped dialog is destroyed and the menu resumed`() {
        disableAnimations()
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        advanceWithoutAnimations()
        val dialog = entry(EventDialog)
        val dialogViewModel = viewModels.getValue(EventDialog)

        backStack.pop()
        advanceWithoutAnimations()

        assertEquals(listOf<OverlayDestination>(MainMenu), composed)
        assertEquals(Lifecycle.State.DESTROYED, dialog.state())
        assertTrue(dialogViewModel.isCleared)
        assertEquals(Lifecycle.State.RESUMED, entry(MainMenu).state())
        // Screen overlay and menu windows only: the dialog window is removed
        assertEquals(2, addedViews.size)
    }

    @Test
    fun `without animations, dialogs displayed over each other are resumed in turn`() {
        disableAnimations()
        backStack.push(EventDialog)
        backStack.push(ClickDialog, displayOverCurrent = true)
        advanceWithoutAnimations()
        assertEquals(Lifecycle.State.STARTED, entry(EventDialog).state())
        assertEquals(Lifecycle.State.RESUMED, entry(ClickDialog).state())

        backStack.pop()
        advanceWithoutAnimations()
        assertEquals(listOf<OverlayDestination>(EventDialog), composed)
        assertEquals(Lifecycle.State.RESUMED, entry(EventDialog).state())
    }

    @Test
    fun `without animations, replaced menu is destroyed`() {
        disableAnimations()
        backStack.push(MainMenu)
        advanceWithoutAnimations()
        val replaced = entry(MainMenu)

        backStack.replaceTop(SelectorMenu)
        advanceWithoutAnimations()

        assertEquals(listOf<OverlayDestination>(SelectorMenu), composed)
        assertEquals(Lifecycle.State.DESTROYED, replaced.state())
        assertEquals(Lifecycle.State.RESUMED, entry(SelectorMenu).state())
    }

    @Test
    fun `without animations, fullscreen entry is resumed then destroyed once removed`() {
        disableAnimations()
        backStack.push(MainMenu)
        backStack.setFullscreen(Tutorial)
        advanceWithoutAnimations()
        val tutorial = checkNotNull(backStack.fullscreen.value)
        assertEquals(Lifecycle.State.RESUMED, tutorial.state())

        backStack.removeFullscreen()
        advanceWithoutAnimations()

        assertEquals(Lifecycle.State.DESTROYED, tutorial.state())
        assertEquals(Lifecycle.State.RESUMED, entry(MainMenu).state())
    }

    @Test
    fun `without animations, suspended windows are restored with the same entries`() {
        disableAnimations()
        backStack.push(MainMenu)
        advanceWithoutAnimations()
        val menu = entry(MainMenu)

        controller.setSuspended(true)
        advanceWithoutAnimations()
        assertEquals(emptyList<OverlayDestination>(), composed)
        assertEquals(Lifecycle.State.CREATED, menu.state())

        controller.setSuspended(false)
        advanceWithoutAnimations()
        assertEquals(Lifecycle.State.RESUMED, menu.state())
    }

    @Test
    fun `without animations, back key pops the dialog`() {
        disableAnimations()
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        advanceWithoutAnimations()

        assertTrue(keyPress(KeyEvent.KEYCODE_BACK))
        advanceWithoutAnimations()

        assertEquals(listOf<OverlayDestination>(MainMenu), backStack.entries.value.map(OverlayEntry::destination))
        assertEquals(Lifecycle.State.RESUMED, entry(MainMenu).state())
    }

    @Test
    fun `without animations, cleared back stack removes all windows`() {
        disableAnimations()
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.setFullscreen(Tutorial)
        advanceWithoutAnimations()

        backStack.clear()
        advanceWithoutAnimations()

        assertEquals(emptyList<View>(), addedViews)
        assertEquals(emptyList<OverlayDestination>(), composed)
    }
}

private const val FRAME_MS = 16L
/** Long enough for the first frames of an animation to be composed, but shorter than any animation. */
private const val FIRST_FRAMES_MS = 50L
/** Longer than any show or hide animation. */
private const val ANIMATIONS_MS = 1_000L
/** Several frames, but shorter than any show or hide animation. */
private const val NO_ANIMATIONS_MS = 100L
