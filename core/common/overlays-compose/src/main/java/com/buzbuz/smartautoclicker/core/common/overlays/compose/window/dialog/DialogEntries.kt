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

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.ui.R as UiR

/**
 * Each dialog has its own sheet, as the View based dialogs have their own window: a dialog hiding the previous
 * one slides in while the previous one slides out, a dialog displayed over the previous one slides in over it,
 * with an additional scrim.
 *
 * The window exit waits for its scrim fade, and the sheets slide out with the same duration.
 */
@Composable
internal fun AnimatedVisibilityScope.DialogEntries(
    entries: List<OverlayEntry>,
    entryContent: @Composable (OverlayEntry) -> Unit,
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
            Box(modifier = Modifier.fillMaxSize()) {
                if (isOverAnotherLayer) {
                    Scrim(
                        modifier = Modifier.animateEnterExit(
                            enter = fadeIn(tween(SHEET_SHOW_DURATION_MS)),
                            exit = fadeOut(tween(SHEET_HIDE_DURATION_MS)),
                        ),
                    )
                }

                Sheet(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .animateEnterExit(
                            enter = slideInVertically(
                                tween(SHEET_SHOW_DURATION_MS, easing = LinearOutSlowInEasing),
                            ) { it },
                            exit = slideOutVertically(
                                tween(SHEET_HIDE_DURATION_MS, easing = FastOutLinearInEasing),
                            ) { it },
                        ),
                ) {
                    entryContent(entry)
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
            .background(SCRIM_COLOR)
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
            .background(sheetBackgroundColor())
            .pointerInput(Unit) { }
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        content()
    }
}

// TODO: use the overlay theme, with dynamic colors
@Composable
private fun sheetBackgroundColor(): Color =
    colorResource(
        if (isSystemInDarkTheme()) UiR.color.md_theme_dark_background
        else UiR.color.md_theme_light_background
    )


private val SCRIM_COLOR = Color.Black.copy(alpha = 0.5f)

/** Same values as Widget.Material3.BottomSheet.Modal. */
private val SHEET_SHAPE = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val SHEET_MAX_WIDTH = 640.dp

private const val SHEET_SHOW_DURATION_MS = 250
private const val SHEET_HIDE_DURATION_MS = 150
