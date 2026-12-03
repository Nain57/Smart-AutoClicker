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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter.events

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.CheckboxField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFilter

/**
 * Selects the events of the last debug report scenario shown in the timeline. Push it over the current dialog, as the
 * user goes back to it right after the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param eventsFilter the filter when the dialog is opened. Its type defines the type of events displayed.
 * @param onFilterSelected called with the selected filter when it is saved, before closing the dialog.
 */
internal class FilteredEventsSelectorDestination(
    val eventsFilter: DebugReportTimelineFilter.Events,
    val onFilterSelected: (DebugReportTimelineFilter.Events) -> Unit,
) : DialogDestination

@Composable
internal fun FilteredEventsSelectorScreen(
    backStack: OverlayBackStack,
    destination: FilteredEventsSelectorDestination,
    viewModel: FilteredEventsSelectorViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    FilteredEventsSelectorDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed {
            destination.onFilterSelected(viewModel.getFilter())
            close()
        },
        onDismissClicked = dropUnlessResumed(block = close),
        onEventStateChanged = viewModel::setFilteredState,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun FilteredEventsSelectorDialog(
    uiState: FilteredEventsSelectorUiState?,
    onSaveClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onEventStateChanged: (eventId: Long, state: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.field_debug_filter_events_title),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ds_ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
                enabled = uiState != null,
            )
        },
    ) {
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.items.isEmpty() -> EmptyListContent(title = stringResource(R.string.title_event_occurrence_empty))

            else -> Box(propagateMinConstraints = true) {
                val listState = rememberLazyListState()
                LazyColumn(state = listState) {
                    itemsIndexed(uiState.items, key = { _, item -> item.eventId }) { index, item ->
                        Column(modifier = Modifier.animateItem()) {
                            if (index > 0) HorizontalDivider()
                            CheckboxField(
                                title = item.eventName,
                                checked = item.eventState,
                                onCheckedChange = { state -> onEventStateChanged(item.eventId, state) },
                                modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l),
                            )
                        }
                    }
                }

                FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun FilteredEventsSelectorDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        FilteredEventsSelectorDialog(
            uiState = FilteredEventsSelectorUiState(
                items = listOf(
                    FilteredEventsSelectorItem(eventId = 1L, eventName = "Collect the daily reward", eventState = true),
                    FilteredEventsSelectorItem(eventId = 2L, eventName = "Close the popup", eventState = false),
                    FilteredEventsSelectorItem(eventId = 3L, eventName = "Start the next level", eventState = true),
                ),
            ),
            onSaveClicked = {},
            onDismissClicked = {},
            onEventStateChanged = { _, _ -> },
        )
    }
}
