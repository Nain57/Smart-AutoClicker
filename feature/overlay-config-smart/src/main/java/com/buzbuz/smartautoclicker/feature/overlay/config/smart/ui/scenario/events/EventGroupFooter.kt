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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * Bar below the events of a group, with the group name and summary, and the buttons moving its events and opening the
 * group configuration.
 *
 * While moving events, the group information is replaced by the move title and the number of selected events, and the
 * buttons by the ones confirming and discarding the events move.
 *
 * @param moveSelectedCount the number of events selected to be moved. Null when not moving events.
 * @param onBackClick called when the back button is clicked. Null to hide it, when the groups list is still visible.
 * Always hidden while moving events.
 */
@Composable
internal fun EventGroupFooter(
    name: String,
    description: String,
    moveSelectedCount: Int?,
    onMoveEventsClick: () -> Unit,
    onConfirmMoveClick: () -> Unit,
    onDiscardMoveClick: () -> Unit,
    onConfigClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
) {
    val isMovingEvents = moveSelectedCount != null
    val title = if (isMovingEvents) stringResource(R.string.title_change_event_group) else name
    val subtitle =
        if (isMovingEvents) pluralStringResource(R.plurals.item_events_selected_count, moveSelectedCount, moveSelectedCount)
        else description

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
                .padding(vertical = KlickrTheme.spacing.s, horizontal = KlickrTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBackClick != null && !isMovingEvents) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        painter = painterResource(R.drawable.ds_ic_back),
                        contentDescription = stringResource(R.string.content_desc_back_to_event_groups),
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(KlickrTheme.spacing.m))
            }

            Column(modifier = Modifier.weight(1f).padding(horizontal = KlickrTheme.spacing.xs)) {
                Text(
                    text = title,
                    style = KlickrTheme.typography.listItemTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = KlickrTheme.typography.listItemDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isMovingEvents) {
                FooterIconButton(
                    icon = R.drawable.ds_ic_confirm,
                    contentDescription = R.string.content_desc_confirm_events_move,
                    onClick = onConfirmMoveClick,
                    enabled = moveSelectedCount > 0,
                )
                FooterIconButton(
                    icon = R.drawable.ds_ic_cancel,
                    contentDescription = R.string.content_desc_discard_events_move,
                    onClick = onDiscardMoveClick,
                )
            } else {
                FooterIconButton(
                    icon = R.drawable.ic_change_event_group,
                    contentDescription = R.string.content_desc_move_events,
                    onClick = onMoveEventsClick,
                )
                FooterIconButton(
                    icon = R.drawable.ds_ic_settings,
                    contentDescription = R.string.content_desc_event_group_config,
                    onClick = onConfigClick,
                )
            }
        }
    }
}

@Composable
private fun FooterIconButton(
    @DrawableRes icon: Int,
    @StringRes contentDescription: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(contentDescription))
    }
}

@ComponentPreviews
@Composable
private fun EventGroupFooterPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                EventGroupFooter(
                    name = "Battle loop",
                    description = eventGroupDescription(eventsCount = 6, isEnabledOnStart = false),
                    moveSelectedCount = null,
                    onMoveEventsClick = {},
                    onConfirmMoveClick = {},
                    onDiscardMoveClick = {},
                    onConfigClick = {},
                    onBackClick = {},
                )
                EventGroupFooter(
                    name = "Default group",
                    description = eventGroupDescription(eventsCount = 0, isEnabledOnStart = true),
                    moveSelectedCount = null,
                    onMoveEventsClick = {},
                    onConfirmMoveClick = {},
                    onDiscardMoveClick = {},
                    onConfigClick = {},
                )
                EventGroupFooter(
                    name = "Shop refresh",
                    description = eventGroupDescription(eventsCount = 3, isEnabledOnStart = true),
                    moveSelectedCount = 0,
                    onMoveEventsClick = {},
                    onConfirmMoveClick = {},
                    onDiscardMoveClick = {},
                    onConfigClick = {},
                    onBackClick = {},
                )
            }
        }
    }
}
