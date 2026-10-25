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

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.AlertDestination

/**
 * Each dialog has its own sheet, as the View based dialogs have their own window: a dialog hiding the previous
 * one slides in while the previous one slides out, a dialog displayed over the previous one slides in over it,
 * with an additional scrim. An AlertDestination is displayed centered, in an alert container instead of a sheet.
 *
 * The window exit waits for its scrim fade, and the sheets slide out with the same duration.
 *
 * The accessibility overlay window is drawn over the system navigation bar, hiding it: the sheets ignore its insets
 * and go down to the bottom of the screen.
 */
@Composable
internal fun AnimatedVisibilityScope.DialogEntries(
    entries: List<OverlayEntry>,
    entryContent: @Composable AnimatedVisibilityScope.(OverlayEntry) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scrim(
            modifier = Modifier.animateEnterExit(
                enter = fadeIn(tween(SHEET_SHOW_DURATION_MS)),
                exit = fadeOut(tween(SHEET_HIDE_DURATION_MS)),
            ),
        )

        DialogAnimatedEntryLayers(
            entries = entries,
            visible = transition.targetState == EnterExitState.Visible,
            modifier = Modifier.fillMaxSize(),
        ) { entry, isOverAnotherLayer ->
            // Not the window scope: the entry must wait for the animation of its own sheet
            val layerScope = this
            Box(modifier = Modifier.fillMaxSize()) {
                if (isOverAnotherLayer) {
                    Scrim(
                        modifier = Modifier.animateEnterExit(
                            enter = fadeIn(tween(SHEET_SHOW_DURATION_MS)),
                            exit = fadeOut(tween(SHEET_HIDE_DURATION_MS)),
                        ),
                    )
                }

                if (entry.destination is AlertDestination) {
                    AlertContainer(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .animateEnterExit(
                                enter = fadeIn(tween(SHEET_SHOW_DURATION_MS)) +
                                        scaleIn(tween(SHEET_SHOW_DURATION_MS), initialScale = ALERT_INITIAL_SCALE),
                                exit = fadeOut(tween(SHEET_HIDE_DURATION_MS)),
                            ),
                    ) {
                        ProvideDialogSizeClass { entryContent(layerScope, entry) }
                    }
                } else {
                    Sheet(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                            .animateEnterExit(
                                enter = slideInVertically(
                                    tween(SHEET_SHOW_DURATION_MS, easing = LinearOutSlowInEasing),
                                ) { it },
                                exit = slideOutVertically(
                                    tween(SHEET_HIDE_DURATION_MS, easing = FastOutLinearInEasing),
                                ) { it },
                            ),
                    ) {
                        ProvideDialogSizeClass { entryContent(layerScope, entry) }
                    }
                }
            }
        }
    }
}

/** Blocks the touches to the sheets below it. As the View based dialogs, touching it doesn't dismiss the dialog. */
@Composable
private fun Scrim(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA))
            .pointerInput(Unit) { },
    )
}

@Composable
private fun Sheet(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .widthIn(max = SHEET_MAX_WIDTH)
            .fillMaxWidth()
            .clip(SHEET_SHAPE)
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { },
    ) {
        content()
    }
}

/** Same values as the Material 3 AlertDialog container. */
@Composable
private fun AlertContainer(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .padding(ALERT_MARGIN)
            .widthIn(min = ALERT_MIN_WIDTH, max = ALERT_MAX_WIDTH)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .pointerInput(Unit) { },
    ) {
        content()
    }
}

/** Same shape as Widget.Material3.BottomSheet.Modal, wider to use more of the screen in landscape. */
private val SHEET_SHAPE = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val SHEET_MAX_WIDTH = 800.dp
private const val SCRIM_ALPHA = 0.5f

private val ALERT_MIN_WIDTH = 280.dp
private val ALERT_MAX_WIDTH = 560.dp
private val ALERT_MARGIN = 24.dp
private const val ALERT_INITIAL_SCALE = 0.9f

private const val SHEET_SHOW_DURATION_MS = 250
private const val SHEET_HIDE_DURATION_MS = 150
