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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.event

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R

/** The enabled state of the event groups, and of their events, after an event occurrence. */
@Composable
internal fun DebugEventsStatePage(viewModel: DebugEventsStateContentViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DebugEventsStateContent(
        uiState = uiState,
        onGroupExpandedChanged = viewModel::setGroupExpanded,
    )
}

@Composable
internal fun DebugEventsStateContent(
    uiState: DebugEventsStateContentUiState,
    onGroupExpandedChanged: (groupId: Long, expanded: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        DebugEventsStateContentUiState.Loading -> Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        DebugEventsStateContentUiState.Empty -> EmptyListContent(
            title = stringResource(R.string.title_event_occurrence_empty),
            modifier = modifier,
        )

        is DebugEventsStateContentUiState.Available -> Box(modifier = modifier, propagateMinConstraints = true) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = KlickrTheme.spacing.s),
            ) {
                uiState.groupsState.forEachIndexed { index, group ->
                    item(key = "group_${group.groupId}") {
                        Column(modifier = Modifier.animateItem()) {
                            if (index > 0) HorizontalDivider()
                            GroupStateRow(
                                item = group,
                                onExpandClicked = { onGroupExpandedChanged(group.groupId, !group.isExpanded) },
                            )
                        }
                    }

                    if (group.isExpanded) {
                        items(group.events, key = { event -> "event_${event.eventId}" }) { event ->
                            Column(modifier = Modifier.animateItem()) {
                                HorizontalDivider()
                                EventStateRow(item = event, isGroupEnabled = group.isEnabled)
                            }
                        }
                    }
                }
            }

            FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
        }
    }
}

@Composable
private fun GroupStateRow(item: DebugEventGroupStateItem, onExpandClicked: () -> Unit) {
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
            tint = MaterialTheme.colorScheme.primary,
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.groupName,
                style = KlickrTheme.typography.listItemTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pluralStringResource(R.plurals.item_event_group_events_count, item.events.size, item.events.size),
                style = KlickrTheme.typography.listItemDescription,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        StateChange(isEnabled = item.isEnabled, haveChanged = item.haveChanged, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** @param isGroupEnabled false when the event is not processed because of its group: the row is drawn muted. */
@Composable
private fun EventStateRow(item: DebugEventStateItem, isGroupEnabled: Boolean) {
    val color =
        if (isGroupEnabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = EVENT_ROW_INDENT)
            .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.eventName,
            modifier = Modifier.weight(1f).padding(end = KlickrTheme.spacing.l),
            style = KlickrTheme.typography.listItemTitle,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        StateChange(isEnabled = item.isEnabled, haveChanged = item.haveChanged, color = color)
    }
}

@Composable
private fun StateChange(isEnabled: Boolean, haveChanged: Boolean, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (haveChanged) {
            StateIcon(isEnabled = !isEnabled, color = color)
            Text(
                text = stringResource(R.string.event_state_changed_separator),
                style = MaterialTheme.typography.bodyLarge,
                color = color,
            )
        }
        StateIcon(isEnabled = isEnabled, color = color)
    }
}

@Composable
private fun StateIcon(isEnabled: Boolean, color: Color) {
    Icon(painter = painterResource(isEnabled.toStateIcon()), contentDescription = null, tint = color)
}

@DrawableRes
private fun Boolean.toStateIcon(): Int =
    if (this) R.drawable.ds_ic_confirm else R.drawable.ds_ic_cancel

/** Event rows content starts below the group name, after the chevron and the group icon. */
private val EVENT_ROW_INDENT = 28.dp

@ScreenPreviews
@Composable
private fun DebugEventsStateContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            DebugEventsStateContent(
                uiState = DebugEventsStateContentUiState.Available(
                    groupsState = listOf(
                        DebugEventGroupStateItem(
                            groupId = 1L,
                            groupName = "Daily rewards",
                            isEnabled = true,
                            haveChanged = false,
                            isExpanded = true,
                            events = listOf(
                                DebugEventStateItem(
                                    eventId = 1L,
                                    eventName = "Collect the daily reward",
                                    isEnabled = true,
                                    haveChanged = false,
                                ),
                                DebugEventStateItem(
                                    eventId = 2L,
                                    eventName = "Close the popup",
                                    isEnabled = false,
                                    haveChanged = true,
                                ),
                            ),
                        ),
                        DebugEventGroupStateItem(
                            groupId = 2L,
                            groupName = "Combat",
                            isEnabled = false,
                            haveChanged = true,
                            isExpanded = true,
                            events = listOf(
                                DebugEventStateItem(
                                    eventId = 3L,
                                    eventName = "Every minute",
                                    isEnabled = true,
                                    haveChanged = false,
                                ),
                            ),
                        ),
                        DebugEventGroupStateItem(
                            groupId = 3L,
                            groupName = "Farming",
                            isEnabled = true,
                            haveChanged = false,
                            isExpanded = false,
                            events = emptyList(),
                        ),
                    ),
                ),
                onGroupExpandedChanged = { _, _ -> },
            )
        }
    }
}
