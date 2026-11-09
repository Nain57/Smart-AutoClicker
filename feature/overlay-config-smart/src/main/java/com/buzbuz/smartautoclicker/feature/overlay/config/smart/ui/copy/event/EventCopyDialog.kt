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
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiImageEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiTriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.event.FixEventsCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.EventListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Selects events to copy into the edited scenario. The copies are added to the scenario before closing the dialog.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param requestTriggerEvents true to copy trigger events, false for screen events.
 * @param onEventsSelected called with the copied events, once they are added to the scenario and the dialog is closed.
 */
internal class EventCopyDestination(
    val requestTriggerEvents: Boolean,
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

            else -> LazyColumn {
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
        }
    }
}

@Composable
private fun EventCopyListItem(
    item: EventCopyItem.EventItem,
    onClick: () -> Unit,
) {
    val checkbox: @Composable () -> Unit = {
        // The item handles the click: without onCheckedChange, the checkbox doesn't reserve a minimum touch target size.
        Checkbox(checked = item.checked, onCheckedChange = null)
    }

    when (item) {
        is EventCopyItem.EventItem.Image -> EventListItem(
            name = item.uiEvent.name,
            enabledOnStartText = item.uiEvent.enabledOnStartTextRes,
            enabledOnStartIcon = item.uiEvent.enabledOnStartIconRes,
            actionsCount = item.uiEvent.actionsCountText,
            conditionsCount = item.uiEvent.conditionsCountText,
            conditionIcon = R.drawable.ic_condition,
            haveError = item.uiEvent.haveError,
            onClick = onClick,
            trailingContent = { checkbox() },
        )

        is EventCopyItem.EventItem.Trigger -> EventListItem(
            name = item.uiEvent.name,
            enabledOnStartText = item.uiEvent.enabledOnStartTextRes,
            enabledOnStartIcon = item.uiEvent.enabledOnStartIconRes,
            actionsCount = item.uiEvent.actionsCountText,
            conditionsCount = item.uiEvent.conditionsCountText,
            conditionIcon = R.drawable.ic_trigger_condition,
            haveError = item.uiEvent.haveError,
            onClick = onClick,
            trailingContent = { checkbox() },
        )
    }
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
                    EventCopyItem.EventItem.Image(
                        uiEvent = previewScreenEvent(id = 1, name = "Collect the daily reward")
                            .toUiImageEvent(inError = false),
                        checked = true,
                    ),
                    EventCopyItem.EventItem.Image(
                        uiEvent = previewScreenEvent(id = 2, name = "Close the ad").toUiImageEvent(inError = true),
                        checked = false,
                    ),
                    EventCopyItem.Header(R.string.list_header_copy_event_all),
                    EventCopyItem.EventItem.Trigger(
                        uiEvent = previewTriggerEvent(id = 3, name = "Timer trigger").toUiTriggerEvent(inError = false),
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

private fun previewScreenEvent(id: Long, name: String): ScreenEvent =
    ScreenEvent(
        id = Identifier(id = id),
        scenarioId = Identifier(id = 1L),
        name = name,
        conditionOperator = 1,
        priority = id.toInt(),
        keepDetecting = false,
        cooldownMs = 0,
    )

private fun previewTriggerEvent(id: Long, name: String): TriggerEvent =
    TriggerEvent(
        id = Identifier(id = id),
        scenarioId = Identifier(id = 1L),
        name = name,
        conditionOperator = 1,
    )
