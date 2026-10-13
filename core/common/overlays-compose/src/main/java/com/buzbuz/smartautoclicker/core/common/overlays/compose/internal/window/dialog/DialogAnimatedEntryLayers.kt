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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.dialog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.isExited

/**
 * Displays [entries] on top of each other, each one with its own show/hide animation, defined by [layer] with
 * [AnimatedVisibilityScope.animateEnterExit].
 *
 * A removed entry is kept until the end of its hide animation, at its position in the stack: entry ids grows with
 * each push, so sorting by id gives the back stack order, including for the removed entries.
 *
 * The composition only reads the layers: they are added, shown, hidden and removed by a SideEffect, once the
 * composition is applied. A new layer is composed hidden, and its show animation starts on the next frame.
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
    val layers = remember { mutableStateMapOf<OverlayEntry, LayerState>() }

    val newLayers = entries
        .withIndex()
        .filter { (_, entry) -> entry !in layers }
        .associate { (index, entry) -> entry to LayerState(isOverAnotherLayer = index > 0) }
    val displayedLayers = layers + newLayers

    // Reading the transition states here recomposes this function once a hide animation is completed.
    val exitedLayers = displayedLayers
        .filter { (entry, state) -> !isLayerShown(entry, entries, visible) && state.visibility.isExited() }
        .keys

    SideEffect {
        layers.putAll(newLayers)
        exitedLayers.forEach(layers::remove)
        layers.forEach { (entry, state) -> state.visibility.targetState = isLayerShown(entry, entries, visible) }
    }

    Box(modifier = modifier) {
        displayedLayers
            .filterKeys { it !in exitedLayers }
            .entries
            .sortedBy { it.key.id }
            .forEach { (entry, state) ->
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

private fun isLayerShown(entry: OverlayEntry, entries: List<OverlayEntry>, visible: Boolean): Boolean =
    visible && entry in entries
