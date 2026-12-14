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

import androidx.lifecycle.ViewModelProvider

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination

import io.mockk.every
import io.mockk.mockkStatic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OverlayWindowsStateTests {

    private data object MainMenu : MenuDestination { override val menuPositionKey: String = "MainMenu" }
    private data object PositionSelector : MenuDestination { override val menuPositionKey: String = "PositionSelector" }
    private data object EventDialog : DialogDestination
    private data object ClickDialog : DialogDestination
    private data object ConfirmDialog : DialogDestination

    private lateinit var backStack: OverlayBackStackImpl

    @Before
    fun setUp() {
        // Plain JVM tests: the logs of the back stack are not available
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        backStack = OverlayBackStackImpl(ViewModelProvider.NewInstanceFactory())
    }

    private fun windowsState(): OverlayWindowsState =
        backStack.entries.value.toWindowsState()

    @Test
    fun `empty back stack has no windows`() {
        assertEquals(OverlayWindowsState.EMPTY, windowsState())
    }

    @Test
    fun `menu only`() {
        backStack.push(MainMenu)

        val state = windowsState()
        assertEquals(MainMenu, state.menu?.destination)
        assertTrue(state.isMenuShown)
        assertTrue(state.dialogs.isEmpty())
        assertFalse(state.isDialogShown)
    }

    @Test
    fun `dialog on top hides the menu`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ClickDialog)

        val state = windowsState()
        assertEquals(MainMenu, state.menu?.destination)
        assertFalse(state.isMenuShown)
        assertEquals(listOf(ClickDialog), state.dialogDestinations())
        assertTrue(state.isDialogShown)
    }

    @Test
    fun `menu opened from a dialog keeps the dialog composed but hidden`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ClickDialog)
        backStack.push(PositionSelector)

        val state = windowsState()
        assertEquals(PositionSelector, state.menu?.destination)
        assertTrue(state.isMenuShown)
        assertEquals(listOf(ClickDialog), state.dialogDestinations())
        assertFalse(state.isDialogShown)
    }

    @Test
    fun `back from the menu restores the dialog`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ClickDialog)
        val clickEntry = backStack.top
        backStack.push(PositionSelector)

        backStack.pop()

        val state = windowsState()
        assertEquals(listOf(clickEntry), state.dialogs)
        assertTrue(state.isDialogShown)
        assertEquals(MainMenu, state.menu?.destination)
        assertFalse(state.isMenuShown)
    }

    @Test
    fun `dialog displayed over previous keeps the previous dialog displayed`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ClickDialog)
        backStack.push(ConfirmDialog, displayOverCurrent = true)

        assertEquals(listOf(ClickDialog, ConfirmDialog), windowsState().dialogDestinations())
    }

    @Test
    fun `dialogs displayed over previous stack until a dialog hiding its previous one`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ConfirmDialog, displayOverCurrent = true)
        backStack.push(ConfirmDialog, displayOverCurrent = true)

        assertEquals(listOf(EventDialog, ConfirmDialog, ConfirmDialog), windowsState().dialogDestinations())
    }

    @Test
    fun `dialog displayed over previous does not stack over a menu`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(PositionSelector)
        backStack.push(ConfirmDialog, displayOverCurrent = true)

        assertEquals(listOf(ConfirmDialog), windowsState().dialogDestinations())
    }

    @Test
    fun `menu over stacked dialogs keeps them for the hidden window`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ConfirmDialog, displayOverCurrent = true)
        backStack.push(PositionSelector)

        val state = windowsState()
        assertEquals(listOf(EventDialog, ConfirmDialog), state.dialogDestinations())
        assertFalse(state.isDialogShown)
    }

    @Test
    fun `same dialog destination can hide or be displayed over the current one`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ClickDialog)
        assertEquals(listOf(ClickDialog), windowsState().dialogDestinations())

        backStack.pop()
        backStack.push(ClickDialog, displayOverCurrent = true)
        assertEquals(listOf(EventDialog, ClickDialog), windowsState().dialogDestinations())
    }

    @Test
    fun `replaced dialog can be displayed over the entry below it`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog)
        backStack.push(ClickDialog)

        backStack.replaceTop(ConfirmDialog, displayOverCurrent = true)

        assertEquals(listOf(EventDialog, ConfirmDialog), windowsState().dialogDestinations())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `menu can't be displayed over the current entry`() {
        backStack.push(MainMenu)
        backStack.push(PositionSelector, displayOverCurrent = true)
    }

    private fun OverlayWindowsState.dialogDestinations(): List<OverlayDestination> =
        dialogs.map(OverlayEntry::destination)
}
