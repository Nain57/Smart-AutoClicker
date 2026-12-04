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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtons
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * The groups of the scenario, each followed by its events when expanded.
 *
 * @param isLocked true when all groups and events are changed by the action: the switches can't be used, but the
 * groups can still be expanded.
 */
@Composable
internal fun GroupToggleTree(
    groups: List<GroupToggleUiItem>,
    isLocked: Boolean,
    onGroupToggleTypeChanged: (groupId: Identifier, type: ToggleEvent.ToggleType?) -> Unit,
    onGroupExpandedChanged: (groupId: Identifier, expanded: Boolean) -> Unit,
    onEventToggleTypeChanged: (eventId: Identifier, type: ToggleEvent.ToggleType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            groups.forEachIndexed { index, group ->
                key(group.groupId.listKey) {
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    GroupToggleListItem(
                        item = group,
                        enabled = !isLocked,
                        onToggleTypeChanged = { type -> onGroupToggleTypeChanged(group.groupId, type) },
                        onExpandClicked = { onGroupExpandedChanged(group.groupId, !group.isExpanded) },
                    )

                    AnimatedVisibility(visible = group.isExpanded) {
                        Column {
                            group.events.forEach { event ->
                                key(event.eventId.listKey) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    EventToggleListItem(
                                        item = event,
                                        onToggleTypeChanged = { type -> onEventToggleTypeChanged(event.eventId, type) },
                                        modifier = Modifier.padding(start = EVENT_ROW_INDENT),
                                        enabled = !isLocked,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupToggleListItem(
    item: GroupToggleUiItem,
    enabled: Boolean,
    onToggleTypeChanged: (ToggleEvent.ToggleType?) -> Unit,
    onExpandClicked: () -> Unit,
) {
    val eventsCount = pluralStringResource(R.plurals.item_event_group_events_count, item.events.size, item.events.size)
    val textColor =
        if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(
                onClickLabel = stringResource(
                    if (item.isExpanded) R.string.content_desc_collapse_event_group
                    else R.string.content_desc_expand_event_group
                ),
                onClick = onExpandClicked,
            )
            .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
            .padding(start = KlickrTheme.spacing.m, end = KlickrTheme.spacing.l),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(
                if (item.isExpanded) R.drawable.ds_ic_chevron_down else R.drawable.ds_ic_chevron_right
            ),
            contentDescription = null,
        )

        Icon(
            painter = painterResource(R.drawable.ds_ic_event_group),
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = KlickrTheme.typography.listItemTitle,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    if (item.hiddenChangesCount == 0) eventsCount
                    else pluralStringResource(
                        R.plurals.item_toggle_event_group_hidden_changes,
                        item.hiddenChangesCount,
                        eventsCount,
                        item.hiddenChangesCount,
                    ),
                style = KlickrTheme.typography.listItemDescription,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        SegmentedButtons(
            items = toggleTypeButtonItems,
            selectedIndex = item.toggleType.toButtonIndex(),
            onSelectionChange = { index -> onToggleTypeChanged(index.toToggleType()) },
            selectionRequired = false,
            enabled = enabled,
        )
    }
}

/** Event rows content starts below the group name, after the chevron and the group icon. */
private val EVENT_ROW_INDENT = 28.dp

@ComponentPreviews
@Composable
private fun GroupToggleTreePreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                GroupToggleTree(
                    groups = listOf(
                        previewGroup(1L, "Farming", isExpanded = false, ToggleEvent.ToggleType.DISABLE, eventsCount = 2),
                        previewGroup(2L, "Combat", isExpanded = true, null, eventsCount = 2,
                            eventTypes = listOf(ToggleEvent.ToggleType.ENABLE)),
                    ),
                    isLocked = false,
                    onGroupToggleTypeChanged = { _, _ -> },
                    onGroupExpandedChanged = { _, _ -> },
                    onEventToggleTypeChanged = { _, _ -> },
                )
                GroupToggleTree(
                    groups = listOf(
                        previewGroup(3L, "Combat", isExpanded = true, ToggleEvent.ToggleType.ENABLE, eventsCount = 2,
                            eventTypes = listOf(ToggleEvent.ToggleType.ENABLE, ToggleEvent.ToggleType.ENABLE)),
                    ),
                    isLocked = true,
                    onGroupToggleTypeChanged = { _, _ -> },
                    onGroupExpandedChanged = { _, _ -> },
                    onEventToggleTypeChanged = { _, _ -> },
                )
            }
        }
    }
}

/** Sample group for the previews, its events are named after their position in the scenario. */
internal fun previewGroup(
    id: Long,
    name: String,
    isExpanded: Boolean,
    toggleType: ToggleEvent.ToggleType?,
    eventsCount: Int,
    eventTypes: List<ToggleEvent.ToggleType?> = emptyList(),
    hiddenChanges: Int = 0,
): GroupToggleUiItem =
    GroupToggleUiItem(
        groupId = Identifier(id = id),
        name = name,
        isExpanded = isExpanded,
        hiddenChangesCount = hiddenChanges,
        toggleType = toggleType,
        events = List(eventsCount) { index ->
            EventToggleUiItem(
                eventId = Identifier(id = id * 100 + index),
                name = "Event ${id * 100 + index}",
                actionsCount = "1",
                conditionsCount = "1",
                conditionIcon = R.drawable.ic_condition,
                toggleType = eventTypes.getOrNull(index),
            )
        },
    )
