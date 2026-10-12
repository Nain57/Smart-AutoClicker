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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.prototype

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.DialogDestination
import com.buzbuz.smartautoclicker.core.ui.R as UiR

/** Empty dialog, to evaluate the dialog window and the navigation between dialogs. */
data class PrototypeDialogDestination(
    val depth: Int,
    override val isDisplayedOverPrevious: Boolean = false,
) : DialogDestination

@Composable
fun PrototypeDialog(
    destination: PrototypeDialogDestination,
    onCloseClicked: () -> Unit,
    onOpenNestedClicked: (isDisplayedOverPrevious: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = colorResource(
        if (isSystemInDarkTheme()) UiR.color.md_theme_dark_onBackground
        else UiR.color.md_theme_light_onBackground
    )
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(UiR.drawable.ic_cancel),
                contentDescription = null,
                colorFilter = ColorFilter.tint(contentColor),
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onCloseClicked)
                    .padding(12.dp),
            )
            BasicText(
                text = "Prototype dialog #${destination.depth}",
                style = TextStyle(color = contentColor, fontSize = 22.sp),
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Decreasing height, to see the sheets below the ones displayed over them
                .height(contentHeight(destination.depth))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            BasicText(
                text = "Lifecycle: $lifecycleState" +
                        if (destination.isDisplayedOverPrevious) " - over previous" else "",
                style = TextStyle(color = contentColor, fontSize = 14.sp),
            )
            PrototypeLink(text = "Open a dialog hiding this one") { onOpenNestedClicked(false) }
            PrototypeLink(text = "Open a dialog over this one") { onOpenNestedClicked(true) }
        }
    }
}

@Composable
internal fun PrototypeLink(text: String, onClick: () -> Unit) {
    BasicText(
        text = text,
        style = TextStyle(color = PROTOTYPE_ACCENT_COLOR, fontSize = 16.sp, fontWeight = FontWeight.Medium),
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(12.dp),
    )
}

private val CONTENT_MAX_HEIGHT = 320.dp
private val CONTENT_MIN_HEIGHT = 160.dp
private val CONTENT_HEIGHT_STEP = 40.dp
internal val PROTOTYPE_ACCENT_COLOR = Color(0xFF448AFF)

private fun contentHeight(depth: Int): Dp =
    (CONTENT_MAX_HEIGHT - CONTENT_HEIGHT_STEP * (depth - 1)).coerceAtLeast(CONTENT_MIN_HEIGHT)
