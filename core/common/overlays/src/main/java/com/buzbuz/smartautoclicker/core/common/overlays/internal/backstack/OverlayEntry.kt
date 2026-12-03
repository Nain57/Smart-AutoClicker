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

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.enableSavedStateHandles
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner

import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.internal.keyevent.OverlayKeyEventHandlers
import com.buzbuz.smartautoclicker.core.common.overlays.internal.viewmodel.OVERLAY_DESTINATION_KEY

import java.io.PrintWriter

/**
 * An instance of a [OverlayDestination] in the [OverlayBackStackImpl].
 *
 * Owns the ViewModels of its destination, independently of the composition: an entry covered by another one is no
 * longer composed (or composed in a hidden window), but keeps its ViewModels until it is popped. They are created by
 * the [defaultViewModelProviderFactory], injecting them with Hilt, see OverlayViewModelComponent.
 *
 * Its SavedStateRegistry is never saved: the overlay windows are not restored after the process death, the
 * SavedStateHandles of its ViewModels live as long as them.
 *
 * Its lifecycle is, whatever the window it is displayed in:
 * - RESUMED while it is the top of the back stack, or the fullscreen entry, and it is shown: its window and its own
 *   show animations are completed. The top of the back stack stays RESUMED below the fullscreen entry. Only a
 *   RESUMED entry receives the touches, the key events and back.
 * - STARTED while it is displayed, but not the top of the back stack (below a dialog displayed over it), or during a
 *   show animation.
 * - CREATED while it is not displayed, or once removed from the back stack while displayed for its exit animation: its
 *   content stops collecting and keeps the last state, instead of showing the end of its edition.
 * - DESTROYED once removed from the back stack and no longer displayed.
 *
 * @param id unique in the back stack lifetime, used as the saveable state key.
 * @param isDisplayedOverPrevious true for a dialog displayed over the previous dialog of the back stack instead of
 *                                hiding it. Chosen when pushing it, see [OverlayBackStackImpl.push].
 */
internal class OverlayEntry(
    val id: Long,
    val destination: OverlayDestination,
    val isDisplayedOverPrevious: Boolean,
    override val defaultViewModelProviderFactory: ViewModelProvider.Factory,
) : ViewModelStoreOwner, HasDefaultViewModelProviderFactory, SavedStateRegistryOwner, LifecycleOwner,
    OnBackPressedDispatcherOwner, Dumpable {

    // Unsafe: no main thread check, allowing the back stack to be unit tested. It is only used on the main thread.
    private val lifecycleRegistry: LifecycleRegistry = LifecycleRegistry.createUnsafe(this)
    private val savedStateController: SavedStateRegistryController = SavedStateRegistryController.create(this)

    override val viewModelStore: ViewModelStore = ViewModelStore()
    override val lifecycle: Lifecycle
        get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    override val defaultViewModelCreationExtras: CreationExtras
        get() = MutableCreationExtras().apply {
            set(SAVED_STATE_REGISTRY_OWNER_KEY, this@OverlayEntry)
            set(VIEW_MODEL_STORE_OWNER_KEY, this@OverlayEntry)
            set(OVERLAY_DESTINATION_KEY, destination)
        }

    /**
     * Receives the BackHandlers of this entry only. Each entry has its own dispatcher: a BackHandler is enabled from
     * STARTED, a window shared by several entries would give back to the ones that are displayed, but not on top.
     *
     * Lazy: only the composed entries need it.
     */
    override val onBackPressedDispatcher: OnBackPressedDispatcher by lazy { OnBackPressedDispatcher() }

    internal val keyEventHandlers: OverlayKeyEventHandlers = OverlayKeyEventHandlers()

    init {
        // The registry must be restored while INITIALIZED, and the SavedStateHandles enabled before STARTED
        savedStateController.performRestore(null)
        enableSavedStateHandles()
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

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
        val currentState = lifecycleRegistry.currentState
        val newState = state.coerceAtLeast(Lifecycle.State.CREATED)
        if (currentState == Lifecycle.State.DESTROYED || currentState == newState) return

        Log.d(TAG, "$this lifecycle: $currentState -> $newState")
        lifecycleRegistry.currentState = newState
    }

    /** Destroys the lifecycle and clears the ViewModels. Ignored once destroyed. */
    internal fun clear() {
        if (lifecycleRegistry.currentState == Lifecycle.State.DESTROYED) return

        Log.d(TAG, "$this cleared: ${lifecycleRegistry.currentState} -> DESTROYED")
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }

    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        writer.apply {
            append(prefix).println(this@OverlayEntry)
            append(prefix.addDumpTabulationLvl())
                .append("lifecycle=${lifecycleRegistry.currentState}; ")
                .append("isDisplayedOverPrevious=$isDisplayedOverPrevious; ")
                .println()
        }
    }

    override fun toString(): String = "OverlayEntry(id=$id, destination=$destination)"
}

private const val TAG = "OverlayEntry"
