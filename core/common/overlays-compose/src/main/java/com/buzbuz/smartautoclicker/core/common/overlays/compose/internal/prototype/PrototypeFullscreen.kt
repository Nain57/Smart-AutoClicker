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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.prototype

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.FullscreenDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.Spotlight

/** Splash screen over the whole overlay UI, to evaluate the fullscreen window. */
internal data object PrototypeFullscreenDestination : FullscreenDestination

/**
 * Tutorial like: shows the brief button of the main menu through the spotlight. Pressing it opens the brief menu
 * below, and closes this overlay.
 *
 * @param briefButtonBounds the bounds of the brief button of the main menu, in screen coordinates.
 */
@Composable
internal fun PrototypeFullscreen(
    briefButtonBounds: Rect?,
    onBriefButtonPressed: () -> Unit,
    onCloseClicked: () -> Unit,
    onOpenDialogBelowClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()

    Box(modifier = modifier.fillMaxSize()) {
        Spotlight(
            target = briefButtonBounds,
            onTargetGestureEnd = { isCompleted -> if (isCompleted) onBriefButtonPressed() },
        )

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                text = "Prototype fullscreen overlay",
                style = TextStyle(color = Color.White, fontSize = 22.sp),
            )
            BasicText(
                text = "Lifecycle: $lifecycleState",
                style = TextStyle(color = Color.White, fontSize = 14.sp),
            )
            BasicText(
                text = "Press the highlighted menu button",
                style = TextStyle(color = Color.White, fontSize = 14.sp),
            )
            // The dialog window is added after this one: it must stay below
            PrototypeLink(text = "Open a dialog below", onClick = onOpenDialogBelowClicked)
            PrototypeLink(text = "Close", onClick = onCloseClicked)
        }
    }
}
