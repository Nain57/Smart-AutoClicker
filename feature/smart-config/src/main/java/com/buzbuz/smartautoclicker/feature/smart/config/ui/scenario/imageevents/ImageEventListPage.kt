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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.imageevents

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ReorderableItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.rememberReorderableLazyListState
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.event.UiImageEvent
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.EventListItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.ListBottomPaddingWithFab
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.listKey

/** The screen events of the scenario, by priority. They can be reordered with a long press and a drag. */
@Composable
internal fun ImageEventListPage(
    onEventClicked: (ScreenEvent) -> Unit,
    viewModel: ImageEventListViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ImageEventList(
        uiState = uiState,
        onEventClicked = onEventClicked,
        onEventsReordered = viewModel::updateEventsPriority,
    )
}

/** @param uiState the state of the list, null while it is loading. */
@Composable
internal fun ImageEventList(
    uiState: ImageEventListUiState?,
    onEventClicked: (ScreenEvent) -> Unit,
    onEventsReordered: (List<UiImageEvent>) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        uiState == null -> Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        uiState.events.isEmpty() -> EmptyListContent(
            title = stringResource(R.string.message_empty_screen_event_title),
            description = stringResource(R.string.message_empty_screen_event_desc),
            modifier = modifier,
        )

        else -> ReorderableImageEventList(uiState.events, onEventClicked, onEventsReordered, modifier)
    }
}

@Composable
private fun ReorderableImageEventList(
    events: List<UiImageEvent>,
    onEventClicked: (ScreenEvent) -> Unit,
    onEventsReordered: (List<UiImageEvent>) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Moved immediately while dragging, the scenario is only updated once the event is dropped
    var orderedEvents by remember(events) { mutableStateOf(events) }
    val reorderState = rememberReorderableLazyListState(
        onMove = { from, to -> orderedEvents = orderedEvents.toMutableList().apply { add(to, removeAt(from)) } },
        onMoveFinished = { onEventsReordered(orderedEvents) },
    )

    LazyColumn(
        modifier = modifier,
        state = reorderState.lazyListState,
        contentPadding = PaddingValues(bottom = ListBottomPaddingWithFab),
    ) {
        itemsIndexed(orderedEvents, key = { _, item -> item.event.id.listKey }) { index, item ->
            ReorderableItem(state = reorderState, key = item.event.id.listKey) { isDragged ->
                Column {
                    EventListItem(
                        name = item.name,
                        enabledOnStartText = item.enabledOnStartTextRes,
                        enabledOnStartIcon = item.enabledOnStartIconRes,
                        actionsCount = item.actionsCountText,
                        conditionsCount = item.conditionsCountText,
                        conditionIcon = R.drawable.ic_condition,
                        haveError = item.haveError,
                        onClick = dropUnlessResumed { onEventClicked(item.event) },
                        modifier = monitoredEventModifier(index),
                        isReorderable = true,
                    )
                    if (!isDragged && index < orderedEvents.lastIndex) HorizontalDivider()
                }
            }
        }
    }
}

private fun monitoredEventModifier(index: Int): Modifier =
    MONITORED_EVENTS.getOrNull(index)
        ?.let { type -> Modifier.tutorialMonitored(type) }
        ?: Modifier

/** The first events of the list, used by the tutorials. */
private val MONITORED_EVENTS = listOf(
    MonitoredViewType.SCENARIO_DIALOG_ITEM_FIRST_EVENT,
    MonitoredViewType.SCENARIO_DIALOG_ITEM_SECOND_EVENT,
    MonitoredViewType.SCENARIO_DIALOG_ITEM_THIRD_EVENT,
    MonitoredViewType.SCENARIO_DIALOG_ITEM_FOURTH_EVENT,
)

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ImageEventListPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ImageEventList(
                uiState = ImageEventListUiState(
                    events = listOf(
                        previewImageEvent(id = 1, name = "Collect the daily reward", haveError = false),
                        previewImageEvent(id = 2, name = "Close the ad", haveError = true),
                    ),
                    isCopyVisible = true,
                ),
                onEventClicked = {},
                onEventsReordered = {},
            )
        }
    }
}

private fun previewImageEvent(id: Long, name: String, haveError: Boolean): UiImageEvent =
    UiImageEvent(
        event = ScreenEvent(
            id = Identifier(id = id),
            scenarioId = Identifier(id = 1L),
            name = name,
            conditionOperator = 1,
            priority = id.toInt(),
            keepDetecting = false,
            cooldownMs = 0,
        ),
        name = name,
        conditionsCountText = "1",
        actionsCountText = "2",
        enabledOnStartTextRes = R.string.item_event_desc_enabled_children,
        enabledOnStartIconRes = R.drawable.ic_confirm,
        haveError = haveError,
    )
