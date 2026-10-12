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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.window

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

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.keyevent.LocalOverlayKeyEventHandlers

/** Renders the UI of a destination. Provided by the app, dispatching to the feature modules. */
typealias OverlayContentProvider = @Composable (OverlayDestination) -> Unit

/**
 * Compose [entry] with its own ViewModelStore and lifecycle.
 *
 * Reports the composition to the [backStack], so a popped entry keeps its ViewModels until it leaves the composition,
 * at the end of its exit animation.
 *
 * While composed, the entry lifecycle follows the one of its window, capped to STARTED if it is neither the top of the
 * back stack nor the fullscreen entry. It is lowered to CREATED by the back stack once no longer composed.
 */
@Composable
internal fun OverlayEntryContent(
    entry: OverlayEntry,
    backStack: OverlayBackStack,
    content: OverlayContentProvider,
) {
    val windowState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val backStackEntries by backStack.entries.collectAsState()
    val fullscreenEntry by backStack.fullscreen.collectAsState()
    val maxState =
        if (backStackEntries.lastOrNull() == entry || fullscreenEntry == entry) Lifecycle.State.RESUMED
        else Lifecycle.State.STARTED

    DisposableEffect(entry) {
        backStack.onEntryComposed(entry)
        onDispose { backStack.onEntryDisposed(entry) }
    }
    SideEffect {
        entry.setLifecycleState(minOf(windowState, maxState))
    }

    CompositionLocalProvider(
        LocalViewModelStoreOwner provides entry,
        LocalLifecycleOwner provides entry,
        LocalOverlayKeyEventHandlers provides entry.keyEventHandlers,
    ) {
        content(entry.destination)
    }
}
