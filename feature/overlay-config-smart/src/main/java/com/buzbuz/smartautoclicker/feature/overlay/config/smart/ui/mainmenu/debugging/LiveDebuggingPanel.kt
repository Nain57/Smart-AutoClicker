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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.debugging

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/** The live debugging values, only observed while the panel is composed. */
@Composable
internal fun LiveDebuggingPanel(
    modifier: Modifier = Modifier,
    viewModel: LiveDebuggingViewModel = viewModel(),
) {
    val lastPositive by viewModel.debugLastPositive.collectAsStateWithLifecycle(initialValue = null)
    val heldEvent by viewModel.debugHeldEvent.collectAsStateWithLifecycle(initialValue = null)
    val displayConfig by viewModel.displayConfig.collectAsStateWithLifecycle(initialValue = null)

    LiveDebuggingPanel(
        lastPositive = lastPositive,
        heldEvent = heldEvent,
        displayConfig = displayConfig ?: return,
        modifier = modifier,
    )
}

/**
 * @param lastPositive the last fulfilled event, null if there is none to display.
 * @param heldEvent the event currently holding a pointer on the screen, null if there is none.
 * @param displayConfig the optional lines to display. The event name is always displayed.
 */
@Composable
internal fun LiveDebuggingPanel(
    lastPositive: LiveDebuggingUiState?,
    heldEvent: String?,
    displayConfig: LiveDebuggingDisplayConfig,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.width(PANEL_WIDTH).height(IntrinsicSize.Min)) {
        VerticalDivider()

        Column(modifier = Modifier.weight(1f)) {
            DebugLine(
                iconRes = lastPositive?.eventIcon,
                text = lastPositive?.eventName.orEmpty(),
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().height(LINE_HEIGHT),
            )

            if (displayConfig.showEventStats) {
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth().height(LINE_HEIGHT)) {
                    DebugLine(
                        iconRes = lastPositive?.let { R.drawable.ds_ic_confirm },
                        text = lastPositive?.eventFulfilledCount.orEmpty(),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    VerticalDivider()
                    DebugLine(
                        iconRes = lastPositive?.let { R.drawable.ic_duration },
                        text = lastPositive?.eventDuration.orEmpty(),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }

            if (displayConfig.showActions) {
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(LINE_HEIGHT)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    lastPositive?.actions?.forEach { action -> ActionIcon(action.icon) }
                }
            }

            if (displayConfig.showHeldFinger) {
                HorizontalDivider()
                DebugLine(
                    iconRes = heldEvent?.let { R.drawable.ic_hold_touch },
                    text = heldEvent.orEmpty(),
                    modifier = Modifier.fillMaxWidth().height(LINE_HEIGHT),
                )
            }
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
        horizontalArrangement = Arrangement.Start,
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

@ComponentPreviews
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
                    LiveDebuggingActionsItem(R.drawable.ic_action_click),
                    LiveDebuggingActionsItem(R.drawable.ic_action_pause),
                ),
            ),
            heldEvent = "Hold the jump button - 3s",
            displayConfig = LiveDebuggingDisplayConfig(showEventStats = true, showActions = true, showHeldFinger = true),
            modifier = Modifier.background(KlickrTheme.overlay.menuBackground),
        )
    }
}

private val PANEL_WIDTH = 200.dp
private val LINE_HEIGHT = 37.5.dp
private val LINE_ICON_SIZE = 18.dp
