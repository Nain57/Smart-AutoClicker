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

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

import com.buzbuz.smartautoclicker.core.common.overlays.compose.keyevent.OverlayKeyEventHandlers

/**
 * An instance of a [OverlayDestination] in the [OverlayBackStack].
 *
 * Owns the ViewModels of its destination, independently of the composition: an entry covered by another one is no
 * longer composed (or composed in a hidden window), but keeps its ViewModels until it is popped.
 *
 * Its lifecycle is, whatever the window it is displayed in:
 * - RESUMED while it is the top of the back stack, or the fullscreen entry, and it is shown: its window and its own
 *   show animations are completed. The top of the back stack stays RESUMED below the fullscreen entry. Only a
 *   RESUMED entry receives the touches, the key events and back.
 * - STARTED while it is displayed, but not the top of the back stack (below a dialog displayed over it, or during its
 *   exit animation), or during a show animation.
 * - CREATED while it is not displayed.
 * - DESTROYED once removed from the back stack and no longer displayed.
 *
 * @param id unique in the back stack lifetime, used as the saveable state key.
 */
class OverlayEntry internal constructor(
    val id: Long,
    val destination: OverlayDestination,
) : ViewModelStoreOwner, LifecycleOwner, OnBackPressedDispatcherOwner {

    // Unsafe: no main thread check, allowing the back stack to be unit tested. It is only used on the main thread.
    private val lifecycleRegistry: LifecycleRegistry = LifecycleRegistry.createUnsafe(this).apply {
        currentState = Lifecycle.State.CREATED
    }

    override val viewModelStore: ViewModelStore = ViewModelStore()
    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    /**
     * Receives the BackHandlers of this entry only. Each entry has its own dispatcher: a BackHandler is enabled from
     * STARTED, a window shared by several entries would give back to the ones that are displayed, but not on top.
     *
     * Lazy: only the composed entries need it.
     */
    override val onBackPressedDispatcher: OnBackPressedDispatcher by lazy { OnBackPressedDispatcher() }

    internal val keyEventHandlers: OverlayKeyEventHandlers = OverlayKeyEventHandlers()

    internal val isResumed: Boolean
        get() = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

    /** @return true if a BackHandler of this entry consumed back. */
    internal fun onBackPressed(): Boolean {
        if (!onBackPressedDispatcher.hasEnabledCallbacks()) return false

        onBackPressedDispatcher.onBackPressed()
        return true
    }

    /** Ignored once destroyed, and never destroys the entry: use [clear] for that. */
    internal fun setLifecycleState(state: Lifecycle.State) {
        if (lifecycleRegistry.currentState == Lifecycle.State.DESTROYED) return
        lifecycleRegistry.currentState = state.coerceAtLeast(Lifecycle.State.CREATED)
    }

    internal fun clear() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }

    override fun toString(): String = "OverlayEntry(id=$id, destination=$destination)"
}
