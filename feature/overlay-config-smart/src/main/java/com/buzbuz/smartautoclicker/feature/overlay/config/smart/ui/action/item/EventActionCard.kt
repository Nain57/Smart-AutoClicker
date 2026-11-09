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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.item

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event.EventChildUiItem

/**
 * An action or a trigger condition of an event, displayed as its icon, with a badge if it is not complete.
 * In two panes dialogs, its name is displayed below the icon.
 */
@Composable
internal fun EventActionCard(
    item: EventChildUiItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalDialogSizeClass.current.isTwoPanes) {
        OutlinedCard(
            onClick = onClick,
            modifier = modifier.size(width = EventChildTwoPanesWidth, height = EventChildTwoPanesHeight),
        ) {
            EventActionIcon(
                item = item,
                iconSize = EventChildTwoPanesIconSize,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(EventChildTwoPanesWidth),
            )

            HorizontalDivider()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = KlickrTheme.spacing.xs, vertical = KlickrTheme.spacing.xxs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        OutlinedCard(onClick = onClick, modifier = modifier.size(EventChildIconSize)) {
            EventActionIcon(
                item = item,
                iconSize = KlickrTheme.dimensions.dropdownIconSize,
                modifier = Modifier.size(EventChildIconSize),
            )
        }
    }
}

@Composable
private fun EventActionIcon(item: EventChildUiItem, iconSize: Dp, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Icon(
            painter = painterResource(item.icon),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .size(iconSize),
        )

        if (item.isInError) {
            ErrorBadge(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(KlickrTheme.spacing.s),
            )
        }
    }
}

private val EventChildIconSize = 48.dp
private val EventChildTwoPanesWidth = 64.dp
private val EventChildTwoPanesHeight = 112.dp
private val EventChildTwoPanesIconSize = 36.dp

@ComponentPreviews
@Composable
private fun EventActionCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                EventActionCardPreviewRow()

                CompositionLocalProvider(
                    LocalDialogSizeClass provides WindowSizeClass(
                        minWidthDp = WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
                        minHeightDp = 0,
                    ),
                ) {
                    EventActionCardPreviewRow()
                }
            }
        }
    }
}

@Composable
private fun EventActionCardPreviewRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
        EventActionCard(
            item = EventChildUiItem(icon = R.drawable.ic_action_click, name = "Click on reward", isInError = false),
            onClick = {},
        )
        EventActionCard(
            item = EventChildUiItem(icon = R.drawable.ic_action_pause, name = "Wait", isInError = true),
            onClick = {},
        )
    }
}
