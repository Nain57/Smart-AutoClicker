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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * An event of the scenario lists: its name, if it is enabled on start, and its number of actions and conditions.
 *
 * @param isReorderable true to display the drag and drop icon at the start.
 * @param isDimmed true to de-emphasize the event name, such as for an event disabled on start.
 * @param trailingContent displayed at the end of the item, such as a checkbox.
 */
@Composable
internal fun EventListItem(
    name: String,
    @StringRes enabledOnStartText: Int,
    @DrawableRes enabledOnStartIcon: Int,
    actionsCount: String,
    conditionsCount: String,
    @DrawableRes conditionIcon: Int,
    haveError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isReorderable: Boolean = false,
    isDimmed: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(KlickrTheme.dimensions.itemHeightBig)
            .clickable(onClick = onClick)
            .padding(end = KlickrTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isReorderable) {
            Icon(
                painter = painterResource(R.drawable.ds_ic_reorder),
                contentDescription = stringResource(R.string.content_desc_drag_and_drop),
                modifier = Modifier.size(KlickrTheme.dimensions.minTouchTarget).padding(KlickrTheme.spacing.m),
            )
        } else {
            Spacer(modifier = Modifier.width(KlickrTheme.spacing.l))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = KlickrTheme.typography.listItemTitle,
                color = if (isDimmed) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                EventCount(
                    icon = enabledOnStartIcon,
                    iconDescription = stringResource(R.string.content_desc_event_state),
                    text = stringResource(enabledOnStartText),
                )
                EventCount(
                    icon = R.drawable.ic_action_click,
                    iconDescription = stringResource(R.string.content_desc_actions_count),
                    text = actionsCount,
                    color = if (haveError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                EventCount(
                    icon = conditionIcon,
                    iconDescription = stringResource(R.string.content_desc_conditions_count),
                    text = conditionsCount,
                )
            }
        }

        trailingContent()
    }
}

/** The key of an event in a LazyColumn: the keys must be saveable in a Bundle. */
internal val Identifier.listKey: String
    get() = "$databaseId/$tempId"

/** Bottom padding of a list displayed below the floating action buttons, to keep its last item reachable. */
internal val ListBottomPaddingWithFab = 88.dp

@Composable
private fun RowScope.EventCount(
    @DrawableRes icon: Int,
    iconDescription: String,
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(icon), contentDescription = iconDescription, tint = color)
        Text(
            text = text,
            style = KlickrTheme.typography.listItemDescription,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@ComponentPreviews
@Composable
private fun EventListItemPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                EventListItem(
                    name = "Collect the daily reward",
                    enabledOnStartText = R.string.item_event_desc_enabled_children,
                    enabledOnStartIcon = R.drawable.ds_ic_confirm,
                    actionsCount = "3",
                    conditionsCount = "1",
                    conditionIcon = R.drawable.ic_condition,
                    haveError = false,
                    onClick = {},
                    isReorderable = true,
                )

                HorizontalDivider()

                EventListItem(
                    name = "Timer trigger",
                    enabledOnStartText = R.string.item_event_desc_disabled_children,
                    enabledOnStartIcon = R.drawable.ds_ic_cancel,
                    actionsCount = "0",
                    conditionsCount = "2",
                    conditionIcon = R.drawable.ic_trigger_condition,
                    haveError = true,
                    onClick = {},
                    isDimmed = true,
                )
            }
        }
    }
}
