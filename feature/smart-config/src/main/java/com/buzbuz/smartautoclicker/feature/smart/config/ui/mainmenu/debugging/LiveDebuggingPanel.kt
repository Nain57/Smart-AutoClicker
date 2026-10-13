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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.mainmenu.debugging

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/** The live debugging values, only observed while the panel is composed. */
@Composable
internal fun LiveDebuggingPanel(
    modifier: Modifier = Modifier,
    viewModel: LiveDebuggingViewModel = viewModel(),
) {
    val lastPositive by viewModel.debugLastPositive.collectAsStateWithLifecycle(initialValue = null)
    val heldEvent by viewModel.debugHeldEvent.collectAsStateWithLifecycle(initialValue = null)

    LiveDebuggingPanel(
        lastPositive = lastPositive,
        heldEvent = heldEvent,
        modifier = modifier,
    )
}

/**
 * @param lastPositive the last fulfilled event, null if there is none to display.
 * @param heldEvent the event currently holding a pointer on the screen, null if there is none.
 */
@Composable
internal fun LiveDebuggingPanel(
    lastPositive: LiveDebuggingUiState?,
    heldEvent: String?,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.size(PANEL_WIDTH, PANEL_HEIGHT)) {
        VerticalSeparator()

        Column(modifier = Modifier.weight(1f)) {
            DebugLine(
                iconRes = lastPositive?.eventIcon,
                text = lastPositive?.eventName.orEmpty(),
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            HorizontalSeparator()

            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                DebugLine(
                    iconRes = lastPositive?.let { R.drawable.ic_confirm },
                    text = lastPositive?.eventFulfilledCount.orEmpty(),
                    modifier = Modifier.weight(1f),
                )
                VerticalSeparator()
                DebugLine(
                    iconRes = lastPositive?.let { R.drawable.ic_duration },
                    text = lastPositive?.eventDuration.orEmpty(),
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
                lastPositive?.actions?.forEach { action -> ActionIcon(action.icon) }
            }
            HorizontalSeparator()

            DebugLine(
                iconRes = heldEvent?.let { R.drawable.ic_hold_touch },
                text = heldEvent.orEmpty(),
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
            style = TextStyle(color = color, fontSize = fontSize, fontWeight = FontWeight.Medium),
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

@Preview
@Composable
private fun LiveDebuggingPanelPreview() {
    KlickrTheme(dynamicColor = false) {
        LiveDebuggingPanel(
            lastPositive = LiveDebuggingUiState(
                eventIcon = R.drawable.ic_condition,
                eventName = "Collect the daily reward",
                eventFulfilledCount = "42",
                eventDuration = "87ms",
                actions = listOf(
                    LiveDebuggingActionsItem(R.drawable.ic_click),
                    LiveDebuggingActionsItem(R.drawable.ic_wait),
                ),
            ),
            heldEvent = "Hold the jump button - 3s",
            modifier = Modifier.background(KlickrTheme.overlay.menuBackground),
        )
    }
}

private val PANEL_WIDTH = 200.dp
private val PANEL_HEIGHT = 150.dp
private val SEPARATOR_THICKNESS = 2.dp
private val LINE_ICON_SIZE = 18.dp
