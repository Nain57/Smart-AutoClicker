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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.window.dialog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.isExited

/**
 * Displays [entries] on top of each other, each one with its own show/hide animation, defined by [layer] with
 * [AnimatedVisibilityScope.animateEnterExit].
 *
 * A removed entry is kept until the end of its hide animation, at its position in the stack: entry ids grows with
 * each push, so sorting by id gives the back stack order, including for the removed entries.
 *
 * @param entries the entries to display, from the bottom-most to the top-most one.
 * @param visible false to hide all entries, for the window exit animation.
 * @param layer the content of a layer. isOverAnotherLayer is true if the entry was displayed over another one when it
 *              was added, and keeps that value until it is removed.
 */
@Composable
internal fun DialogAnimatedEntryLayers(
    entries: List<OverlayEntry>,
    visible: Boolean,
    modifier: Modifier = Modifier,
    layer: @Composable AnimatedVisibilityScope.(entry: OverlayEntry, isOverAnotherLayer: Boolean) -> Unit,
) {
    // Not a snapshot state: only updated here, the composition is driven by the entries and the transition states.
    val layers = remember { mutableMapOf<OverlayEntry, LayerState>() }

    entries.forEachIndexed { index, entry ->
        val state = layers.getOrPut(entry) { LayerState(isOverAnotherLayer = index > 0) }
        state.visibility.targetState = visible
    }
    layers.forEach { (entry, state) ->
        if (entry !in entries) state.visibility.targetState = false
    }
    // Reading the transition states here recomposes this function once an exit animation is completed.
    layers.entries.removeAll { (_, state) -> state.visibility.isExited() }

    Box(modifier = modifier) {
        layers.entries.sortedBy { it.key.id }.forEach { (entry, state) ->
            key(entry.id) {
                AnimatedVisibility(
                    visibleState = state.visibility,
                    enter = EnterTransition.None,
                    exit = ExitTransition.None,
                ) {
                    layer(entry, state.isOverAnotherLayer)
                }
            }
        }
    }
}

private class LayerState(val isOverAnotherLayer: Boolean) {
    val visibility: MutableTransitionState<Boolean> = MutableTransitionState(false)
}
