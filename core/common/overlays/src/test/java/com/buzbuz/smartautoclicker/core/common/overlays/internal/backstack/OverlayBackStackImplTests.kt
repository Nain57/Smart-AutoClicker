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
package com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack

import android.util.Log

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.AlertDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.FullscreenDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination

import io.mockk.every
import io.mockk.mockkStatic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

import java.io.PrintWriter
import java.io.StringWriter

class OverlayBackStackImplTests {

    private data object MainMenu : MenuDestination { override val menuPositionKey: String = "MainMenu" }
    private data object PositionSelector : MenuDestination { override val menuPositionKey: String = "PositionSelector" }
    private data object EventDialog : DialogDestination
    private data object ClickDialog : DialogDestination
    private data object WarningAlert : AlertDestination
    private data object Tutorial : FullscreenDestination
    private data object OtherTutorial : FullscreenDestination

    class TestViewModel : ViewModel() {
        var isCleared: Boolean = false
            private set

        override fun onCleared() {
            isCleared = true
        }
    }

    private lateinit var backStack: OverlayBackStackImpl

    @Before
    fun setUp() {
        // Plain JVM tests: the logs of the back stack are not available
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        backStack = OverlayBackStackImpl(ViewModelProvider.NewInstanceFactory())
    }

    private fun destinations(): List<OverlayDestination> =
        backStack.entries.value.map(OverlayEntry::destination)

    private fun OverlayEntry.testViewModel(): TestViewModel =
        ViewModelProvider(this)[TestViewModel::class.java]

    @Test
    fun `push adds entries with unique ids`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.pop()
        backStack.push(EventDialog)

        assertEquals(listOf(MainMenu, EventDialog), destinations())
        assertEquals(listOf(0L, 2L), backStack.entries.value.map(OverlayEntry::id))
    }

    @Test
    fun `alert is always displayed over the previous entry`() {
        backStack.push(EventDialog)
        backStack.push(WarningAlert, displayOverCurrent = false)
        backStack.replaceTop(WarningAlert, displayOverCurrent = false)

        assertEquals(listOf(false, true), backStack.entries.value.map(OverlayEntry::isDisplayedOverPrevious))
    }

    @Test
    fun `pop clears the popped entry ViewModels only`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        val menuViewModel = backStack.entries.value[0].testViewModel()
        val dialogViewModel = backStack.entries.value[1].testViewModel()

        assertTrue(backStack.pop())

        assertTrue(dialogViewModel.isCleared)
        assertFalse(menuViewModel.isCleared)
        assertEquals(listOf(MainMenu), destinations())
    }

    @Test
    fun `pop on empty back stack does nothing`() {
        assertFalse(backStack.pop())
    }

    @Test
    fun `top destination follows the back stack, without the fullscreen one`() {
        assertNull(backStack.topDestination.value)

        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.setFullscreen(Tutorial)
        assertEquals(EventDialog, backStack.topDestination.value)

        backStack.replaceTop(ClickDialog)
        assertEquals(ClickDialog, backStack.topDestination.value)

        backStack.pop()
        assertEquals(MainMenu, backStack.topDestination.value)

        backStack.clear()
        assertNull(backStack.topDestination.value)
    }

    @Test
    fun `popUpTo keeps the matching entry when not inclusive`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ClickDialog)
        backStack.push(PositionSelector)
        val clickViewModel = backStack.entries.value[2].testViewModel()
        val selectorViewModel = backStack.entries.value[3].testViewModel()

        assertTrue(backStack.popUpTo { it == EventDialog })

        assertEquals(listOf(MainMenu, EventDialog), destinations())
        assertTrue(clickViewModel.isCleared)
        assertTrue(selectorViewModel.isCleared)
    }

    @Test
    fun `popUpTo inclusive removes the matching entry`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ClickDialog)

        assertTrue(backStack.popUpTo(inclusive = true) { it == EventDialog })

        assertEquals(listOf(MainMenu), destinations())
    }

    @Test
    fun `popUpTo without match does nothing`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)

        assertFalse(backStack.popUpTo { it == ClickDialog })

        assertEquals(listOf(MainMenu, EventDialog), destinations())
    }

    @Test
    fun `popUpTo entry is not mistaken for another entry of the same destination`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(EventDialog)
        val bottomDialog = backStack.entries.value[1]

        assertTrue(backStack.popUpTo(bottomDialog, inclusive = true))

        assertEquals(listOf(MainMenu), destinations())
    }

    @Test
    fun `popUpTo entry keeps the entry when not inclusive`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ClickDialog)
        val menu = backStack.entries.value[0]

        assertTrue(backStack.popUpTo(menu))

        assertEquals(listOf(MainMenu), destinations())
    }

    @Test
    fun `popUpTo removed entry does nothing`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        val dialog = backStack.entries.value[1]
        backStack.pop()
        backStack.push(ClickDialog)

        assertFalse(backStack.popUpTo(dialog, inclusive = true))

        assertEquals(listOf(MainMenu, ClickDialog), destinations())
    }

    @Test
    fun `replaceTop swaps the top entry and clears it`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        val eventViewModel = backStack.entries.value[1].testViewModel()

        backStack.replaceTop(ClickDialog)

        assertEquals(listOf(MainMenu, ClickDialog), destinations())
        assertTrue(eventViewModel.isCleared)
    }

    @Test
    fun `popped entry is cleared only once no longer composed`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        val dialogEntry = backStack.entries.value[1]
        val dialogViewModel = dialogEntry.testViewModel()
        backStack.onEntryComposed(dialogEntry)

        backStack.pop()
        assertFalse(dialogViewModel.isCleared)

        backStack.onEntryDisposed(dialogEntry)
        assertTrue(dialogViewModel.isCleared)
    }

    @Test
    fun `entry composed twice is cleared after the last disposal`() {
        backStack.push(MainMenu)
        val menuEntry = backStack.entries.value[0]
        val menuViewModel = menuEntry.testViewModel()
        backStack.onEntryComposed(menuEntry)
        backStack.onEntryComposed(menuEntry)

        backStack.pop()
        backStack.onEntryDisposed(menuEntry)
        assertFalse(menuViewModel.isCleared)

        backStack.onEntryDisposed(menuEntry)
        assertTrue(menuViewModel.isCleared)
    }

    @Test
    fun `entry disposed while still in the back stack is not cleared`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        val dialogEntry = backStack.entries.value[1]
        val dialogViewModel = dialogEntry.testViewModel()

        // Covered by a menu: the dialog window exits, but the entry is still in the back stack
        backStack.onEntryComposed(dialogEntry)
        backStack.push(PositionSelector)
        backStack.onEntryDisposed(dialogEntry)

        assertFalse(dialogViewModel.isCleared)
    }

    @Test
    fun `clear removes and clears all entries`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        val viewModels = backStack.entries.value.map { it.testViewModel() }

        backStack.clear()

        assertNull(backStack.top)
        assertTrue(viewModels.all(TestViewModel::isCleared))
    }

    @Test
    fun `new entry is created`() {
        backStack.push(MainMenu)

        assertEquals(Lifecycle.State.CREATED, backStack.entries.value[0].lifecycle.currentState)
    }

    @Test
    fun `entry disposed while still in the back stack goes back to created`() {
        backStack.push(MainMenu)
        val menuEntry = backStack.entries.value[0]
        backStack.onEntryComposed(menuEntry)
        menuEntry.setLifecycleState(Lifecycle.State.RESUMED)

        backStack.push(EventDialog)
        menuEntry.setLifecycleState(Lifecycle.State.STARTED)
        backStack.onEntryDisposed(menuEntry)

        assertEquals(Lifecycle.State.CREATED, menuEntry.lifecycle.currentState)
    }

    @Test
    fun `popped entry is destroyed once no longer composed`() {
        backStack.push(MainMenu)
        val menuEntry = backStack.entries.value[0]
        backStack.onEntryComposed(menuEntry)
        menuEntry.setLifecycleState(Lifecycle.State.RESUMED)

        backStack.pop()
        assertEquals(Lifecycle.State.CREATED, menuEntry.lifecycle.currentState)

        backStack.onEntryDisposed(menuEntry)
        assertEquals(Lifecycle.State.DESTROYED, menuEntry.lifecycle.currentState)
    }

    @Test
    fun `no entry is resumed right after a push`() {
        backStack.push(MainMenu)
        val menuEntry = backStack.entries.value[0]
        backStack.onEntryComposed(menuEntry)
        menuEntry.setLifecycleState(Lifecycle.State.RESUMED)

        backStack.push(EventDialog)

        assertEquals(Lifecycle.State.STARTED, menuEntry.lifecycle.currentState)
        assertEquals(Lifecycle.State.CREATED, backStack.top?.lifecycle?.currentState)
    }

    @Test
    fun `popped entry is stopped right away while still composed`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        val menuEntry = backStack.entries.value[0]
        val dialogEntry = backStack.entries.value[1]
        backStack.onEntryComposed(dialogEntry)
        dialogEntry.setLifecycleState(Lifecycle.State.RESUMED)

        backStack.pop()

        assertEquals(Lifecycle.State.CREATED, dialogEntry.lifecycle.currentState)
        assertEquals(Lifecycle.State.CREATED, menuEntry.lifecycle.currentState)
    }

    @Test
    fun `replaced top entry is stopped right away while still composed`() {
        backStack.push(EventDialog)
        val eventEntry = backStack.entries.value[0]
        backStack.onEntryComposed(eventEntry)
        eventEntry.setLifecycleState(Lifecycle.State.RESUMED)

        backStack.replaceTop(ClickDialog)

        assertEquals(Lifecycle.State.CREATED, eventEntry.lifecycle.currentState)
    }

    @Test
    fun `top entry stays resumed below a new fullscreen entry`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        val dialogEntry = backStack.entries.value[1]
        dialogEntry.setLifecycleState(Lifecycle.State.RESUMED)

        backStack.setFullscreen(Tutorial)

        assertEquals(Lifecycle.State.RESUMED, dialogEntry.lifecycle.currentState)
    }

    @Test
    fun `removed fullscreen entry is stopped right away while still composed`() {
        backStack.setFullscreen(Tutorial)
        val tutorialEntry = backStack.fullscreen.value!!
        backStack.onEntryComposed(tutorialEntry)
        tutorialEntry.setLifecycleState(Lifecycle.State.RESUMED)

        backStack.removeFullscreen()

        assertEquals(Lifecycle.State.CREATED, tutorialEntry.lifecycle.currentState)
    }

    @Test
    fun `destroyed entry lifecycle can't be changed`() {
        backStack.push(MainMenu)
        val menuEntry = backStack.entries.value[0]
        backStack.pop()

        menuEntry.setLifecycleState(Lifecycle.State.RESUMED)

        assertEquals(Lifecycle.State.DESTROYED, menuEntry.lifecycle.currentState)
    }

    @Test
    fun `fullscreen entry is held next to the back stack`() {
        backStack.push(MainMenu)

        backStack.setFullscreen(Tutorial)

        assertEquals(Tutorial, backStack.fullscreen.value?.destination)
        assertEquals(listOf(MainMenu), destinations())
    }

    @Test
    fun `fullscreen entry is kept while navigating in the back stack`() {
        backStack.push(MainMenu)
        backStack.setFullscreen(Tutorial)
        val tutorialEntry = backStack.fullscreen.value

        backStack.push(EventDialog)
        backStack.pop()

        assertEquals(tutorialEntry, backStack.fullscreen.value)
    }

    @Test
    fun `setting the same fullscreen destination keeps its entry`() {
        backStack.setFullscreen(Tutorial)
        val tutorialEntry = backStack.fullscreen.value!!
        val tutorialViewModel = tutorialEntry.testViewModel()

        backStack.setFullscreen(Tutorial)

        assertEquals(tutorialEntry, backStack.fullscreen.value)
        assertFalse(tutorialViewModel.isCleared)
    }

    @Test
    fun `setting another fullscreen destination replaces and clears the entry`() {
        backStack.setFullscreen(Tutorial)
        val tutorialViewModel = backStack.fullscreen.value!!.testViewModel()

        backStack.setFullscreen(OtherTutorial)

        assertEquals(OtherTutorial, backStack.fullscreen.value?.destination)
        assertTrue(tutorialViewModel.isCleared)
    }

    @Test
    fun `fullscreen entry ids are unique with the back stack ones`() {
        backStack.push(MainMenu)
        backStack.setFullscreen(Tutorial)
        backStack.push(EventDialog)

        assertEquals(1L, backStack.fullscreen.value?.id)
        assertEquals(listOf(0L, 2L), backStack.entries.value.map(OverlayEntry::id))
    }

    @Test
    fun `removed fullscreen entry is cleared only once no longer composed`() {
        backStack.setFullscreen(Tutorial)
        val tutorialEntry = backStack.fullscreen.value!!
        val tutorialViewModel = tutorialEntry.testViewModel()
        backStack.onEntryComposed(tutorialEntry)

        backStack.removeFullscreen()
        assertNull(backStack.fullscreen.value)
        assertFalse(tutorialViewModel.isCleared)

        backStack.onEntryDisposed(tutorialEntry)
        assertTrue(tutorialViewModel.isCleared)
    }

    @Test
    fun `fullscreen entry disposed while still set goes back to created`() {
        backStack.setFullscreen(Tutorial)
        val tutorialEntry = backStack.fullscreen.value!!
        val tutorialViewModel = tutorialEntry.testViewModel()
        backStack.onEntryComposed(tutorialEntry)
        tutorialEntry.setLifecycleState(Lifecycle.State.RESUMED)

        // Hidden window, for the keyguard...
        backStack.onEntryDisposed(tutorialEntry)

        assertEquals(Lifecycle.State.CREATED, tutorialEntry.lifecycle.currentState)
        assertFalse(tutorialViewModel.isCleared)
    }

    @Test
    fun `clear removes and clears the fullscreen entry`() {
        backStack.push(MainMenu)
        backStack.setFullscreen(Tutorial)
        val tutorialViewModel = backStack.fullscreen.value!!.testViewModel()

        backStack.clear()

        assertNull(backStack.fullscreen.value)
        assertTrue(tutorialViewModel.isCleared)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fullscreen destination can't be pushed`() {
        backStack.push(Tutorial)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fullscreen destination can't replace the top`() {
        backStack.push(MainMenu)
        backStack.replaceTop(Tutorial)
    }

    @Test
    fun `entry lifecycle is never set below created`() {
        backStack.push(MainMenu)
        val menuEntry = backStack.entries.value[0]

        menuEntry.setLifecycleState(Lifecycle.State.DESTROYED)

        assertEquals(Lifecycle.State.CREATED, menuEntry.lifecycle.currentState)
    }

    @Test
    fun `dump lists the entries, the fullscreen one and the removed ones still composed`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.setFullscreen(Tutorial)
        val dialogEntry = backStack.entries.value[1]
        backStack.onEntryComposed(dialogEntry)
        backStack.pop()

        val dump = StringWriter().also { backStack.dump(PrintWriter(it)) }.toString()

        assertEquals(
            listOf(
                "* OverlayBackStack:",
                "  - compositionCounts={1=1}",
                "  - Entries:",
                "    OverlayEntry(id=0, destination=MainMenu)",
                "      lifecycle=CREATED; isDisplayedOverPrevious=false; ",
                "  - Fullscreen:",
                "    OverlayEntry(id=2, destination=Tutorial)",
                "      lifecycle=CREATED; isDisplayedOverPrevious=false; ",
                "  - Removed, still composed:",
                "    OverlayEntry(id=1, destination=EventDialog)",
                "      lifecycle=CREATED; isDisplayedOverPrevious=false; ",
            ),
            dump.lines().filter(String::isNotEmpty),
        )
    }

    @Test
    fun `dump of an empty back stack`() {
        val dump = StringWriter().also { backStack.dump(PrintWriter(it)) }.toString()

        assertEquals(
            listOf(
                "* OverlayBackStack:",
                "  - compositionCounts={}",
                "  - Entries: empty",
                "  - Fullscreen: empty",
                "  - Removed, still composed: empty",
            ),
            dump.lines().filter(String::isNotEmpty),
        )
    }
}
