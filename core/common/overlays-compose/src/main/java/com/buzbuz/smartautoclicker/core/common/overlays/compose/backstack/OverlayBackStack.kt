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
import androidx.lifecycle.ViewModelProvider

import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayEntryViewModelFactory

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import java.io.PrintWriter
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The single back stack of the overlay UI, shared by all windows.
 *
 * Menus and dialogs are interleaved in it (menu -> dialog -> dialog -> menu -> ...): which window displays what is
 * derived from it by [toWindowsState]. Changing it is synchronous and has no window side effects.
 *
 * The [fullscreen] entry is held next to it: displayed over all its entries, it is not part of their navigation.
 *
 * A removed entry is cleared (its ViewModels and lifecycle are destroyed) once it is no longer composed: a popped
 * entry is still composed during its exit animation, and must keep its ViewModels until then.
 *
 * An entry that is no longer the top (or the fullscreen one) leaves RESUMED as soon as the back stack changes, without
 * waiting for the next composition: a user interaction received meanwhile (a fast double tap, two fingers on two
 * buttons) must not navigate from it again. The new entry becomes RESUMED once composed and shown, as usual.
 */
@Singleton
class OverlayBackStack @Inject constructor(
    @param:OverlayEntryViewModelFactory private val viewModelFactory: ViewModelProvider.Factory,
) : Dumpable {

    private var nextEntryId: Long = 0L

    private val _entries: MutableStateFlow<List<OverlayEntry>> = MutableStateFlow(emptyList())
    val entries: StateFlow<List<OverlayEntry>> = _entries.asStateFlow()

    val top: OverlayEntry?
        get() = _entries.value.lastOrNull()

    private val _fullscreen: MutableStateFlow<OverlayEntry?> = MutableStateFlow(null)
    /** Displayed over all the [entries], see [FullscreenDestination]. */
    val fullscreen: StateFlow<OverlayEntry?> = _fullscreen.asStateFlow()

    /**
     * Number of compositions displaying each entry. Can be more than one during an interrupted animation.
     * Concurrent: it is iterated by [dump], from a binder thread.
     */
    private val compositionCounts: MutableMap<OverlayEntry, Int> = ConcurrentHashMap()

    /**
     * @param displayOverCurrent true to display the dialog [destination] over the current top entry, if it is a dialog.
     *                           False to hide the current dialog while [destination] is displayed. Only allowed for a
     *                           [DialogDestination].
     */
    @MainThread
    fun push(destination: OverlayDestination, displayOverCurrent: Boolean = false) {
        requireNotFullscreen(destination)
        setEntries(_entries.value + newEntry(destination, displayOverCurrent))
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

    /**
     * Pop entries until [entry]. Unlike the destination based [popUpTo], it is not mistaken for another entry of the
     * same destination.
     *
     * @return true if [entry] was found, false otherwise. Nothing is popped in that case.
     */
    @MainThread
    internal fun popUpTo(entry: OverlayEntry, inclusive: Boolean = false): Boolean {
        val current = _entries.value
        val index = current.indexOf(entry)
        if (index == -1) return false

        setEntries(current.take(if (inclusive) index else index + 1))
        return true
    }

    /**
     * Replace the top entry with [destination], or push it if the stack is empty.
     *
     * @param displayOverCurrent as for [push], relative to the entry below the replaced one.
     */
    @MainThread
    fun replaceTop(destination: OverlayDestination, displayOverCurrent: Boolean = false) {
        requireNotFullscreen(destination)
        setEntries(_entries.value.dropLast(1) + newEntry(destination, displayOverCurrent))
    }

    /** Removes all entries, including the fullscreen one. */
    @MainThread
    fun clear() {
        setEntries(emptyList())
        removeFullscreen()
    }

    /** Display [destination] over the back stack, replacing the current fullscreen entry unless it is the same. */
    @MainThread
    fun setFullscreen(destination: FullscreenDestination) {
        if (_fullscreen.value?.destination == destination) return
        setFullscreenEntry(newEntry(destination))
    }

    @MainThread
    fun removeFullscreen() {
        setFullscreenEntry(null)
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
        if (entry in _entries.value || entry == _fullscreen.value) entry.setLifecycleState(Lifecycle.State.CREATED)
        else entry.clear()
    }

    private fun newEntry(destination: OverlayDestination, isDisplayedOverPrevious: Boolean = false): OverlayEntry {
        require(!isDisplayedOverPrevious || destination is DialogDestination) {
            "$destination can't be displayed over the current entry, only a DialogDestination can"
        }
        return OverlayEntry(nextEntryId++, destination, isDisplayedOverPrevious, viewModelFactory)
    }

    private fun setEntries(newEntries: List<OverlayEntry>) {
        val previousTop = _entries.value.lastOrNull()
        val removedEntries = _entries.value - newEntries.toSet()
        _entries.value = newEntries

        if (previousTop != null && previousTop != newEntries.lastOrNull()) pauseIfResumed(previousTop)

        removedEntries.asReversed().forEach(::clearIfNotComposed)
    }

    private fun setFullscreenEntry(newEntry: OverlayEntry?) {
        val removedEntry = _fullscreen.value
        _fullscreen.value = newEntry

        removedEntry?.let(::pauseIfResumed)
        removedEntry?.let(::clearIfNotComposed)
    }

    private fun pauseIfResumed(entry: OverlayEntry) {
        if (entry.isResumed) entry.setLifecycleState(Lifecycle.State.STARTED)
    }

    private fun clearIfNotComposed(entry: OverlayEntry) {
        if (entry !in compositionCounts) entry.clear()
    }

    private fun requireNotFullscreen(destination: OverlayDestination) {
        require(destination !is FullscreenDestination) { "$destination can't be pushed, use setFullscreen" }
    }


    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        val contentPrefix = prefix.addDumpTabulationLvl()
        val itemPrefix = contentPrefix.addDumpTabulationLvl()

        val entries = _entries.value
        val fullscreen = _fullscreen.value
        val compositions = compositionCounts.toMap()
        val exitingEntries = compositions.keys.filter { it !in entries && it != fullscreen }.sortedBy(OverlayEntry::id)

        writer.apply {
            append(prefix).println("* OverlayBackStack:")
            append(contentPrefix).append("- compositionCounts=")
                .println(compositions.entries.sortedBy { it.key.id }.joinToString(prefix = "{", postfix = "}") {
                    "${it.key.id}=${it.value}"
                })

            dumpEntries("Entries", entries, contentPrefix, itemPrefix)
            dumpEntries("Fullscreen", listOfNotNull(fullscreen), contentPrefix, itemPrefix)
            dumpEntries("Removed, still composed", exitingEntries, contentPrefix, itemPrefix)
        }
    }

    private fun PrintWriter.dumpEntries(
        title: String,
        entries: List<OverlayEntry>,
        prefix: CharSequence,
        itemPrefix: CharSequence,
    ) {
        append(prefix).append("- $title:")
        if (entries.isEmpty()) {
            append(" empty").println()
            return
        }

        println()
        entries.forEach { entry -> entry.dump(this, itemPrefix) }
    }
}
