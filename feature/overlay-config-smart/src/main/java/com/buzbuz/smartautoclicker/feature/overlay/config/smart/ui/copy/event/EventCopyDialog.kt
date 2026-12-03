/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.event

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SearchDialogTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ListHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.event.FixEventsCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.EventListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Selects events to copy into a group of the edited scenario. The copies are added to the group before closing the
 * dialog.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param groupId the identifier of the group receiving the copies.
 * @param onEventsSelected called with the copied events, once they are added to the scenario and the dialog is closed.
 */
internal class EventCopyDestination(
    val groupId: Identifier,
    val onEventsSelected: (List<Event>) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.EVENT_COPY
}

@Composable
internal fun EventCopyScreen(
    backStack: OverlayBackStack,
    destination: EventCopyDestination,
    viewModel: EventCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    EventCopyDialog(
        uiState = uiState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onDismissClicked = dropUnlessResumed(block = close),
        onEventClicked = viewModel::toggleCheckedForCopy,
        onCopyClicked = dropUnlessResumed {
            val saveAndClose: (List<Event>) -> Unit = { events ->
                viewModel.saveCopyEvents(events)
                close()
                destination.onEventsSelected(events)
            }

            val copyEvents = viewModel.getEventsCopy()
            if (viewModel.eventsCopyShouldWarnUser(copyEvents)) {
                backStack.push(
                    FixEventsCopyDestination(eventsToCopy = copyEvents, onFixConfirmed = saveAndClose),
                    displayOverCurrent = true,
                )
                return@dropUnlessResumed
            }

            saveAndClose(copyEvents)
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun EventCopyDialog(
    uiState: EventCopyUiState?,
    onSearchQueryChange: (String) -> Unit,
    onDismissClicked: () -> Unit,
    onEventClicked: (Event) -> Unit,
    onCopyClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        topBar = {
            SearchDialogTopBar(
                title = stringResource(R.string.dialog_overlay_title_copy_from),
                searchHint = stringResource(R.string.search_view_hint_event_copy),
                onSearchQueryChange = onSearchQueryChange,
                onDismissClick = onDismissClicked,
            ) {
                ActionIconButton(
                    icon = R.drawable.ds_ic_copy,
                    contentDescription = stringResource(R.string.content_desc_copy_button),
                    onClick = onCopyClicked,
                    style = IconButtonStyle.Filled,
                    enabled = uiState?.canBeCopied == true,
                )
            }
        },
        modifier = modifier,
        minHeight = KlickrTheme.dimensions.dialogNavigationMinHeight,
    ) {
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.items.isEmpty() -> EmptyListContent(title = stringResource(R.string.message_empty_copy))

            else -> Box(propagateMinConstraints = true) {
                val listState = rememberLazyListState()
                LazyColumn(state = listState) {
                    itemsIndexed(uiState.items, key = { _, item -> item.listKey }) { index, item ->
                        when (item) {
                            is EventCopyItem.Header ->
                                ListHeader(title = stringResource(item.title), modifier = Modifier.animateItem())

                            is EventCopyItem.EventItem -> Column(modifier = Modifier.animateItem()) {
                                if (uiState.items.getOrNull(index - 1) is EventCopyItem.EventItem) HorizontalDivider()
                                EventCopyListItem(item = item, onClick = { onEventClicked(item.uiEvent.event) })
                            }
                        }
                    }
                }

                FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
            }
        }
    }
}

@Composable
private fun EventCopyListItem(
    item: EventCopyItem.EventItem,
    onClick: () -> Unit,
) {
    EventListItem(
        name = item.uiEvent.name,
        conditionsCount = item.uiEvent.conditionsCountText,
        actionsCount = item.uiEvent.actionsCountText,
        isEnabledOnStart = item.uiEvent.event.enabledOnStart,
        executionFlow = item.uiEvent.event.executionFlow,
        cooldownMs = item.uiEvent.event.cooldownMs,
        haveError = item.uiEvent.haveError,
        onClick = onClick,
        trailingContent = {
            // The item handles the click: without onCheckedChange, the checkbox doesn't reserve a minimum touch
            // target size.
            Checkbox(checked = item.checked, onCheckedChange = null)
        },
    )
}

private val EventCopyItem.listKey: String
    get() = when (this) {
        is EventCopyItem.Header -> "header/$title"
        is EventCopyItem.EventItem -> "event/${uiEvent.event.id.listKey}"
    }

@ScreenPreviews
@Composable
private fun EventCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        EventCopyDialog(
            uiState = EventCopyUiState(
                items = listOf(
                    EventCopyItem.Header(R.string.list_header_copy_event_this),
                    EventCopyItem.EventItem(
                        uiEvent = previewEvent(id = 1, name = "Collect the daily reward").toUiEvent(inError = false),
                        checked = true,
                    ),
                    EventCopyItem.EventItem(
                        uiEvent = previewEvent(id = 2, name = "Close the ad").toUiEvent(inError = true),
                        checked = false,
                    ),
                    EventCopyItem.Header(R.string.list_header_copy_event_all),
                    EventCopyItem.EventItem(
                        uiEvent = previewEvent(id = 3, name = "Skip the intro").toUiEvent(inError = false),
                        checked = false,
                    ),
                ),
                canBeCopied = true,
            ),
            onSearchQueryChange = {},
            onDismissClicked = {},
            onEventClicked = {},
            onCopyClicked = {},
        )
    }
}

private fun previewEvent(id: Long, name: String): Event =
    Event(
        id = Identifier(id = id),
        groupId = Identifier(id = 1L),
        name = name,
        enabledOnStart = true,
        actions = emptyList(),
        conditions = emptyList(),
        executionFlow = EventExecutionFlow.BREAK_FRAME,
        cooldownMs = 0,
        priority = id.toInt(),
    )
