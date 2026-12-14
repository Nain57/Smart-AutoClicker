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

import android.os.Build

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.internal.viewmodel.OVERLAY_DESTINATION_KEY

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Robolectric: the SavedStateHandles are backed by Bundles. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class OverlayEntryTests {

    private data object MainMenu : MenuDestination { override val menuPositionKey: String = "MainMenu" }
    private data class EventDialog(val eventId: Long) : DialogDestination

    /** Mimics the Hilt factory: a ViewModel injected with its destination and a SavedStateHandle. */
    class TestViewModel(
        val destination: OverlayDestination,
        val savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        var isCleared: Boolean = false
            private set

        override fun onCleared() {
            check(!isCleared) { "Cleared twice" }
            isCleared = true
        }
    }

    private object TestFactory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
            TestViewModel(checkNotNull(extras[OVERLAY_DESTINATION_KEY]), extras.createSavedStateHandle()) as T
    }

    private lateinit var backStack: OverlayBackStackImpl

    @Before
    fun setUp() {
        backStack = OverlayBackStackImpl(TestFactory)
    }

    private fun OverlayEntry.testViewModel(): TestViewModel =
        ViewModelProvider(this)[TestViewModel::class.java]

    @Test
    fun `entry is created with the CREATED state`() {
        backStack.push(MainMenu)

        assertEquals(Lifecycle.State.CREATED, backStack.entries.value[0].lifecycle.currentState)
    }

    @Test
    fun `default factory creates the ViewModels with their entry destination`() {
        backStack.push(MainMenu)
        backStack.push(EventDialog(eventId = 42L))

        assertEquals(MainMenu, backStack.entries.value[0].testViewModel().destination)
        assertEquals(EventDialog(eventId = 42L), backStack.entries.value[1].testViewModel().destination)
    }

    @Test
    fun `SavedStateHandle is kept while the entry is in the back stack`() {
        backStack.push(EventDialog(eventId = 42L))
        val entry = backStack.entries.value[0]
        entry.testViewModel().savedStateHandle[KEY] = "value"

        backStack.push(MainMenu)
        entry.setLifecycleState(Lifecycle.State.RESUMED)
        entry.setLifecycleState(Lifecycle.State.CREATED)

        assertSame(entry.testViewModel().savedStateHandle, entry.testViewModel().savedStateHandle)
        assertEquals("value", entry.testViewModel().savedStateHandle.get<String>(KEY))
    }

    @Test
    fun `clear destroys the entry once`() {
        backStack.push(MainMenu)
        val entry = backStack.entries.value[0]
        val viewModel = entry.testViewModel()
        val events = mutableListOf<Lifecycle.Event>()
        entry.lifecycle.addObserver(LifecycleEventObserver { _, event -> events.add(event) })
        events.clear()

        entry.clear()
        entry.clear()

        assertEquals(listOf(Lifecycle.Event.ON_DESTROY), events)
        assertTrue(viewModel.isCleared)
    }
}

private const val KEY = "key"
