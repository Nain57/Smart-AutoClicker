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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OverlayBackStackTests {

    private data object MainMenu : MenuDestination
    private data object PositionSelector : MenuDestination
    private data object EventDialog : DialogDestination
    private data object ClickDialog : DialogDestination

    class TestViewModel : ViewModel() {
        var isCleared: Boolean = false
            private set

        override fun onCleared() {
            isCleared = true
        }
    }

    private lateinit var backStack: OverlayBackStack

    @Before
    fun setUp() {
        backStack = OverlayBackStack()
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
        menuEntry.setLifecycleState(Lifecycle.State.STARTED)
        assertEquals(Lifecycle.State.STARTED, menuEntry.lifecycle.currentState)

        backStack.onEntryDisposed(menuEntry)
        assertEquals(Lifecycle.State.DESTROYED, menuEntry.lifecycle.currentState)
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
    fun `entry lifecycle is never set below created`() {
        backStack.push(MainMenu)
        val menuEntry = backStack.entries.value[0]

        menuEntry.setLifecycleState(Lifecycle.State.DESTROYED)

        assertEquals(Lifecycle.State.CREATED, menuEntry.lifecycle.currentState)
    }
}
