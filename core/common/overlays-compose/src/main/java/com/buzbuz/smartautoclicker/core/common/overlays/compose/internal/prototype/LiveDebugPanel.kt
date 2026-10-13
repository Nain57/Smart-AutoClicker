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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.ui.R as UiR

import kotlinx.coroutines.delay

import kotlin.random.Random

@Immutable
internal data class LiveDebugInfo(
    val eventName: String,
    val fulfilledCount: Int,
    val conditionComputeTimeMs: Long,
    val actionIcons: List<Int>,
    val heldEventName: String?,
)

/** Mimics the debug values of a running detection, updated at each processed frame. */
@Composable
internal fun rememberDummyLiveDebugInfo(): LiveDebugInfo {
    var info by remember { mutableStateOf(DUMMY_EVENTS.first()) }

    LaunchedEffect(Unit) {
        var fulfilledCount = 0
        while (true) {
            delay(DUMMY_FRAME_INTERVAL_MS)
            fulfilledCount++
            info = DUMMY_EVENTS[(fulfilledCount / DUMMY_FRAMES_PER_EVENT) % DUMMY_EVENTS.size].copy(
                fulfilledCount = fulfilledCount,
                conditionComputeTimeMs = Random.nextLong(20, 180),
            )
        }
    }

    return info
}

/** Same layout as the View based layout_debug of the smart main menu. */
@Composable
internal fun LiveDebugPanel(info: LiveDebugInfo, modifier: Modifier = Modifier) {
    Row(modifier = modifier.size(PANEL_WIDTH, PANEL_HEIGHT)) {
        VerticalSeparator()

        Column(modifier = Modifier.weight(1f)) {
            DebugLine(
                iconRes = UiR.drawable.ic_condition,
                text = info.eventName,
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            HorizontalSeparator()

            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                DebugLine(
                    iconRes = UiR.drawable.ic_confirm,
                    text = info.fulfilledCount.toString(),
                    modifier = Modifier.weight(1f),
                )
                VerticalSeparator()
                DebugLine(
                    iconRes = UiR.drawable.ic_duration,
                    text = "${info.conditionComputeTimeMs}ms",
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalSeparator()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                info.actionIcons.forEach { iconRes -> ActionIcon(iconRes) }
            }
            HorizontalSeparator()

            DebugLine(
                iconRes = info.heldEventName?.let { UiR.drawable.ic_hold_touch },
                text = info.heldEventName ?: "",
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
    }
}

@Composable
private fun DebugLine(
    @DrawableRes iconRes: Int?,
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 13.sp,
) {
    val color = KlickrTheme.overlay.menuContent

    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.size(LINE_ICON_SIZE),
            )
            Spacer(Modifier.width(4.dp))
        }

        BasicText(
            text = text,
            style = TextStyle(
                color = KlickrTheme.overlay.menuContent,
                fontSize = fontSize,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActionIcon(@DrawableRes iconRes: Int) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = null,
        colorFilter = ColorFilter.tint(KlickrTheme.overlay.viewPrimary),
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .size(24.dp),
    )
}

@Composable
private fun VerticalSeparator() {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(SEPARATOR_THICKNESS)
            .background(KlickrTheme.overlay.viewPrimary),
    )
}

@Composable
private fun HorizontalSeparator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(SEPARATOR_THICKNESS)
            .background(KlickrTheme.overlay.viewPrimary),
    )
}

/** Same values as the overlay_debug_panel dimens of feature:smart-config. */
private val PANEL_WIDTH = 200.dp
private val PANEL_HEIGHT = 150.dp
private val SEPARATOR_THICKNESS = 2.dp
private val LINE_ICON_SIZE = 18.dp

private const val DUMMY_FRAME_INTERVAL_MS = 100L
private const val DUMMY_FRAMES_PER_EVENT = 15

private val DUMMY_EVENTS = listOf(
    LiveDebugInfo(
        eventName = "Detect the play button",
        fulfilledCount = 0,
        conditionComputeTimeMs = 0,
        actionIcons = listOf(UiR.drawable.ic_click, UiR.drawable.ic_wait),
        heldEventName = null,
    ),
    LiveDebugInfo(
        eventName = "Collect the daily reward",
        fulfilledCount = 0,
        conditionComputeTimeMs = 0,
        actionIcons = listOf(UiR.drawable.ic_gesture, UiR.drawable.ic_wait, UiR.drawable.ic_click),
        heldEventName = "Hold the jump button",
    ),
    LiveDebugInfo(
        eventName = "Close the ad popup with a very long name",
        fulfilledCount = 0,
        conditionComputeTimeMs = 0,
        actionIcons = listOf(UiR.drawable.ic_intent, UiR.drawable.ic_toggle_event, UiR.drawable.ic_change_counter),
        heldEventName = null,
    ),
)
