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

import androidx.annotation.MainThread
import androidx.lifecycle.Lifecycle

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import javax.inject.Inject
import javax.inject.Singleton

/**
 * The single back stack of the overlay UI, shared by all windows.
 *
 * Menus and dialogs are interleaved in it (menu -> dialog -> dialog -> menu -> ...): which window displays what is
 * derived from it by [toWindowsState]. Changing it is synchronous and has no window side effects.
 *
 * A removed entry is cleared (its ViewModels and lifecycle are destroyed) once it is no longer composed: a popped
 * entry is still composed during its exit animation, and must keep its ViewModels until then.
 */
@Singleton
class OverlayBackStack @Inject constructor() {

    private var nextEntryId: Long = 0L

    private val _entries: MutableStateFlow<List<OverlayEntry>> = MutableStateFlow(emptyList())
    val entries: StateFlow<List<OverlayEntry>> = _entries.asStateFlow()

    val top: OverlayEntry?
        get() = _entries.value.lastOrNull()

    /** Number of compositions displaying each entry. Can be more than one during an interrupted animation. */
    private val compositionCounts: MutableMap<OverlayEntry, Int> = mutableMapOf()

    @MainThread
    fun push(destination: OverlayDestination) {
        setEntries(_entries.value + newEntry(destination))
    }

    /** @return true if an entry was popped, false if the back stack was empty. */
    @MainThread
    fun pop(): Boolean {
        val current = _entries.value
        if (current.isEmpty()) return false

        setEntries(current.dropLast(1))
        return true
    }

    /**
     * Pop entries until the top-most one matching [predicate].
     *
     * @return true if a matching entry was found, false otherwise. Nothing is popped in that case.
     */
    @MainThread
    fun popUpTo(inclusive: Boolean = false, predicate: (OverlayDestination) -> Boolean): Boolean {
        val current = _entries.value
        val index = current.indexOfLast { predicate(it.destination) }
        if (index == -1) return false

        setEntries(current.take(if (inclusive) index else index + 1))
        return true
    }

    /** Replace the top entry with [destination], or push it if the stack is empty. */
    @MainThread
    fun replaceTop(destination: OverlayDestination) {
        setEntries(_entries.value.dropLast(1) + newEntry(destination))
    }

    @MainThread
    fun clear() {
        setEntries(emptyList())
    }

    @MainThread
    internal fun onEntryComposed(entry: OverlayEntry) {
        compositionCounts[entry] = (compositionCounts[entry] ?: 0) + 1
    }

    @MainThread
    internal fun onEntryDisposed(entry: OverlayEntry) {
        val count = compositionCounts[entry] ?: return
        if (count > 1) {
            compositionCounts[entry] = count - 1
            return
        }

        compositionCounts.remove(entry)
        if (entry in _entries.value) entry.setLifecycleState(Lifecycle.State.CREATED)
        else entry.clear()
    }

    private fun newEntry(destination: OverlayDestination): OverlayEntry =
        OverlayEntry(nextEntryId++, destination)

    private fun setEntries(newEntries: List<OverlayEntry>) {
        val removedEntries = _entries.value - newEntries.toSet()
        _entries.value = newEntries

        removedEntries.asReversed()
            .filterNot(compositionCounts::containsKey)
            .forEach(OverlayEntry::clear)
    }
}
