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
package com.buzbuz.smartautoclicker.core.common.overlays.internal.window

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner

import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.internal.keyevent.LocalOverlayKeyEventHandlers

/**
 * Compose [entry] with its own ViewModelStore, SavedStateRegistry and lifecycle.
 *
 * Reports the composition to the [backStack], so a popped entry keeps its ViewModels until it leaves the composition,
 * at the end of its exit animation.
 *
 * While composed, the entry lifecycle follows the one of its window, capped to STARTED if it is neither the top of the
 * back stack nor the fullscreen entry, or if its own show animation is not completed. It is lowered to CREATED by the
 * back stack once no longer composed, or once removed from it while still composed for its exit animation.
 *
 * The BackHandlers of the content are registered to the dispatcher of the entry: the window only gives back to its top
 * entry, never to an entry displayed below it.
 *
 * @param isShown true once the show animation of the entry in its window is completed.
 */
@Composable
internal fun OverlayEntryContent(
    entry: OverlayEntry,
    backStack: OverlayBackStackImpl,
    content: OverlayContentProvider,
    isShown: Boolean,
) {
    val windowState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val backStackEntries by backStack.entries.collectAsState()
    val fullscreenEntry by backStack.fullscreen.collectAsState()
    val isTop = backStackEntries.lastOrNull() == entry || fullscreenEntry == entry
    val isRemoved = entry !in backStackEntries && fullscreenEntry != entry
    val maxState = when {
        isRemoved -> Lifecycle.State.CREATED
        isTop && isShown -> Lifecycle.State.RESUMED
        else -> Lifecycle.State.STARTED
    }
    // Read in the composition, not in the SideEffect: a read there doesn't recompose on the window lifecycle changes
    val entryState = minOf(windowState, maxState)

    DisposableEffect(entry) {
        backStack.onEntryComposed(entry)
        onDispose { backStack.onEntryDisposed(entry) }
    }
    SideEffect {
        entry.setLifecycleState(entryState)
    }

    CompositionLocalProvider(
        LocalViewModelStoreOwner provides entry,
        LocalLifecycleOwner provides entry,
        LocalSavedStateRegistryOwner provides entry,
        LocalOnBackPressedDispatcherOwner provides entry,
        LocalOverlayKeyEventHandlers provides entry.keyEventHandlers,
    ) {
        content(entry.destination)
    }
}
