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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier

import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.WINDOW_HIDE_DURATION_MS
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.WINDOW_SHOW_DURATION_MS

/** Only one fullscreen entry at a time: cross fade when it is replaced. */
@Composable
internal fun SplashEntries(
    entries: List<OverlayEntry>,
    touchForwarder: TouchForwarder,
    entryContent: @Composable AnimatedVisibilityScope.(OverlayEntry) -> Unit,
) {
    CompositionLocalProvider(LocalTouchForwardingWindow provides touchForwarder) {
        EntriesCrossFade(entries, entryContent)
    }
}

@Composable
private fun EntriesCrossFade(
    entries: List<OverlayEntry>,
    entryContent: @Composable AnimatedVisibilityScope.(OverlayEntry) -> Unit,
) {
    AnimatedContent(
        targetState = entries.last(),
        transitionSpec = {
            fadeIn(tween(WINDOW_SHOW_DURATION_MS)) togetherWith fadeOut(tween(WINDOW_HIDE_DURATION_MS))
        },
        contentKey = OverlayEntry::id,
        modifier = Modifier.fillMaxSize(),
        label = "FullscreenEntryTransition",
    ) { entry ->
        entryContent(this, entry)
    }
}
