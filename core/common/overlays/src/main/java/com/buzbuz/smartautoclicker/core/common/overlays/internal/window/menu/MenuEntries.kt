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
package com.buzbuz.smartautoclicker.core.common.overlays.internal.window.menu

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntSize

import com.buzbuz.smartautoclicker.core.common.overlays.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.WINDOW_HIDE_DURATION_MS
import com.buzbuz.smartautoclicker.core.common.overlays.internal.window.WINDOW_SHOW_DURATION_MS

/**
 * Displays the last entry of the back stack, fading through between the menus.
 *
 * The content is measured in a [LookaheadScope] and its sizes are given to [onContentMeasured]: the lookahead pass
 * gives the size at the end of the animations, the approach pass the currently animated one.
 *
 * [onEntryComposed] and [onEntryDisposed] are called when the content of an entry enters and leaves the composition:
 * while fading through, the previous entry stays composed until its exit animation is completed.
 */
@Composable
internal fun AnimatedVisibilityScope.MenuEntries(
    entries: List<OverlayEntry>,
    menuWindow: OverlayMenuWindow,
    screenOverlayWindow: ScreenOverlayWindow,
    onContentMeasured: (size: IntSize, isLookahead: Boolean) -> Unit,
    onEntryComposed: (OverlayEntry) -> Unit,
    onEntryDisposed: (OverlayEntry) -> Unit,
    entryContent: @Composable AnimatedVisibilityScope.(OverlayEntry) -> Unit,
) {
    val windowAnimation = remember(transition) {
        MenuVisibilityAnimation(
            transition = transition,
            enterSpec = tween(WINDOW_SHOW_DURATION_MS),
            exitSpec = tween(WINDOW_HIDE_DURATION_MS),
        )
    }

    CompositionLocalProvider(
        LocalOverlayMenuWindow provides menuWindow,
        LocalScreenOverlayWindow provides screenOverlayWindow,
    ) {
        LookaheadScope {
            Box(
                modifier = Modifier
                    // The window size lags behind the content one: never let it constrain the content
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .reportContentSize(onContentMeasured),
            ) {
                // Only one menu at a time: fade through between them
                AnimatedContent(
                    targetState = entries.last(),
                    transitionSpec = {
                        fadeIn(tween(ENTRY_ENTER_DURATION_MS, delayMillis = ENTRY_EXIT_DURATION_MS)) togetherWith
                                fadeOut(tween(ENTRY_EXIT_DURATION_MS))
                    },
                    contentKey = OverlayEntry::id,
                    label = "MenuEntryTransition",
                ) { entry ->
                    // The window moves to the position of a menu once it is the only one: the previous one has exited
                    DisposableEffect(entry) {
                        onEntryComposed(entry)
                        onDispose { onEntryDisposed(entry) }
                    }

                    val animations = remember(transition) {
                        listOf(
                            windowAnimation,
                            MenuVisibilityAnimation(
                                transition = transition,
                                enterSpec = tween(ENTRY_ENTER_DURATION_MS, delayMillis = ENTRY_EXIT_DURATION_MS),
                                exitSpec = tween(ENTRY_EXIT_DURATION_MS),
                            ),
                        )
                    }

                    CompositionLocalProvider(LocalMenuVisibilityAnimations provides animations) {
                        entryContent(this@AnimatedContent, entry)
                    }
                }
            }
        }
    }
}

private fun Modifier.reportContentSize(onMeasured: (size: IntSize, isLookahead: Boolean) -> Unit): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        onMeasured(IntSize(placeable.width, placeable.height), isLookingAhead)

        layout(placeable.width, placeable.height) {
            placeable.place(0, 0)
        }
    }

/** Fade through between two menus. */
private const val ENTRY_ENTER_DURATION_MS = 210
private const val ENTRY_EXIT_DURATION_MS = 90
