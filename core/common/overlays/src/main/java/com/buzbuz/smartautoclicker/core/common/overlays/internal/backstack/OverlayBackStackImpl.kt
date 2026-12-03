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

import androidx.annotation.MainThread
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider

import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.AlertDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.FullscreenDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayEntryViewModelFactory

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import java.io.PrintWriter
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Which window displays what is derived from the [entries] by [toWindowsState]. Changing them has no window side
 * effects. The [fullscreen] entry is held next to them.
 *
 * A removed entry is cleared (its ViewModels and lifecycle are destroyed) once it is no longer composed: a popped
 * entry is still composed during its exit animation, and must keep its ViewModels until then.
 *
 * An entry that is no longer the top (or the fullscreen one) leaves RESUMED as soon as the back stack changes, without
 * waiting for the next composition: a user interaction received meanwhile (a fast double tap, two fingers on two
 * buttons) must not navigate from it again. The new entry becomes RESUMED once composed and shown, as usual.
 *
 * A removed entry still composed for its exit animation is lowered to CREATED right away: its lifecycle aware
 * collections stop and keep their last values. Closing a dialog usually ends the edition it displays right after the
 * pop, and its content must not show that empty state while sliding out.
 */
@Singleton
internal class OverlayBackStackImpl @Inject constructor(
    @param:OverlayEntryViewModelFactory private val viewModelFactory: ViewModelProvider.Factory,
) : OverlayBackStack, Dumpable {

    private var nextEntryId: Long = 0L

    private val _entries: MutableStateFlow<List<OverlayEntry>> = MutableStateFlow(emptyList())
    val entries: StateFlow<List<OverlayEntry>> = _entries.asStateFlow()

    val top: OverlayEntry?
        get() = _entries.value.lastOrNull()

    private val _topDestination: MutableStateFlow<OverlayDestination?> = MutableStateFlow(null)
    override val topDestination: StateFlow<OverlayDestination?> = _topDestination.asStateFlow()

    private val _fullscreen: MutableStateFlow<OverlayEntry?> = MutableStateFlow(null)
    /** Displayed over all the [entries], see [FullscreenDestination]. */
    val fullscreen: StateFlow<OverlayEntry?> = _fullscreen.asStateFlow()

    /**
     * Number of compositions displaying each entry. Can be more than one during an interrupted animation.
     * Concurrent: it is iterated by [dump], from a binder thread.
     */
    private val compositionCounts: MutableMap<OverlayEntry, Int> = ConcurrentHashMap()

    @MainThread
    override fun push(destination: OverlayDestination, displayOverCurrent: Boolean) {
        requireNotFullscreen(destination)
        setEntries("push", _entries.value + newEntry(destination, displayOverCurrent))
    }

    @MainThread
    override fun pop(): Boolean {
        val current = _entries.value
        if (current.isEmpty()) return false

        setEntries("pop", current.dropLast(1))
        return true
    }

    @MainThread
    override fun popUpTo(inclusive: Boolean, predicate: (OverlayDestination) -> Boolean): Boolean {
        val current = _entries.value
        val index = current.indexOfLast { predicate(it.destination) }
        if (index == -1) {
            Log.d(TAG, "popUpTo(inclusive=$inclusive): no matching destination, nothing popped")
            return false
        }

        setEntries("popUpTo(inclusive=$inclusive)", current.take(if (inclusive) index else index + 1))
        return true
    }

    /**
     * Pop entries until [entry]. Unlike the destination based [popUpTo], it is not mistaken for another entry of the
     * same destination.
     *
     * @return true if [entry] was found, false otherwise. Nothing is popped in that case.
     */
    @MainThread
    fun popUpTo(entry: OverlayEntry, inclusive: Boolean = false): Boolean {
        val current = _entries.value
        val index = current.indexOf(entry)
        if (index == -1) {
            Log.d(TAG, "popUpTo($entry, inclusive=$inclusive): entry not in the back stack, nothing popped")
            return false
        }

        setEntries("popUpTo(${entry.id}, inclusive=$inclusive)", current.take(if (inclusive) index else index + 1))
        return true
    }

    @MainThread
    override fun replaceTop(destination: OverlayDestination, displayOverCurrent: Boolean) {
        requireNotFullscreen(destination)
        setEntries("replaceTop", _entries.value.dropLast(1) + newEntry(destination, displayOverCurrent))
    }

    @MainThread
    override fun clear() {
        setEntries("clear", emptyList())
        removeFullscreen()
    }

    @MainThread
    override fun setFullscreen(destination: FullscreenDestination) {
        if (_fullscreen.value?.destination == destination) return
        setFullscreenEntry(newEntry(destination))
    }

    @MainThread
    override fun removeFullscreen() {
        setFullscreenEntry(null)
    }

    @MainThread
    fun onEntryComposed(entry: OverlayEntry) {
        val count = (compositionCounts[entry] ?: 0) + 1
        compositionCounts[entry] = count
        Log.d(TAG, "$entry composed, compositions=$count")
    }

    @MainThread
    fun onEntryDisposed(entry: OverlayEntry) {
        val count = compositionCounts[entry]
        if (count == null) {
            Log.w(TAG, "$entry disposed, but it was not composed")
            return
        }
        Log.d(TAG, "$entry disposed, compositions=${count - 1}")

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
        return OverlayEntry(
            id = nextEntryId++,
            destination = destination,
            isDisplayedOverPrevious = isDisplayedOverPrevious || destination is AlertDestination,
            defaultViewModelProviderFactory = viewModelFactory,
        )
    }

    /** @param operation the back stack operation, for the logs. */
    private fun setEntries(operation: String, newEntries: List<OverlayEntry>) {
        val previousTop = _entries.value.lastOrNull()
        val removedEntries = _entries.value - newEntries.toSet()
        if (_entries.value == newEntries) {
            Log.d(TAG, "$operation: back stack unchanged")
            return
        }

        Log.d(TAG, "$operation: back stack=${newEntries.toLogString()}, removed=${removedEntries.toLogString()}")
        _entries.value = newEntries
        _topDestination.value = newEntries.lastOrNull()?.destination

        if (previousTop != null && previousTop != newEntries.lastOrNull()) pauseIfResumed(previousTop)

        removedEntries.asReversed().forEach(::onEntryRemoved)
    }

    private fun setFullscreenEntry(newEntry: OverlayEntry?) {
        val removedEntry = _fullscreen.value
        if (removedEntry == newEntry) return

        Log.d(TAG, "fullscreen: $removedEntry -> $newEntry")
        _fullscreen.value = newEntry

        removedEntry?.let(::onEntryRemoved)
    }

    private fun pauseIfResumed(entry: OverlayEntry) {
        if (entry.isResumed) entry.setLifecycleState(Lifecycle.State.STARTED)
    }

    private fun onEntryRemoved(entry: OverlayEntry) {
        if (entry !in compositionCounts) {
            entry.clear()
            return
        }

        Log.d(TAG, "$entry removed, cleared once no longer composed")
        entry.setLifecycleState(Lifecycle.State.CREATED)
    }

    private fun requireNotFullscreen(destination: OverlayDestination) {
        require(destination !is FullscreenDestination) { "$destination can't be pushed, use setFullscreen" }
    }

    private fun List<OverlayEntry>.toLogString(): String =
        joinToString(prefix = "[", postfix = "]") { "${it.id}:${it.destination}" }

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

private const val TAG = "OverlayBackStack"
