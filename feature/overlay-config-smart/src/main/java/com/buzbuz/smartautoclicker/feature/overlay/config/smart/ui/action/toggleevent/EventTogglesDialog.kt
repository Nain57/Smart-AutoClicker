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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtons
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ListHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Selects the change of state of each event of the scenario. The action edition must be started before pushing it,
 * the toggles are created for the edited action. Push it over the current dialog, as the user goes back to it right
 * after the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param scenarioEvents the events that can be toggled.
 * @param eventToggles the current toggles of the action.
 * @param onConfirmClicked called with the new toggles of the action, before closing the dialog.
 * @param onDismissed called when the dialog is closed without confirmation.
 */
internal class EventTogglesDestination(
    val scenarioEvents: List<Event>,
    val eventToggles: List<EventToggle>,
    val onConfirmClicked: (List<EventToggle>) -> Unit,
    val onDismissed: () -> Unit = {},
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.EVENT_TOGGLES
}

@Composable
internal fun EventTogglesScreen(
    backStack: OverlayBackStack,
    destination: EventTogglesDestination,
    viewModel: EventTogglesViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }
    val dismiss: () -> Unit = {
        close()
        destination.onDismissed()
    }

    BackHandler(onBack = dismiss)

    EventTogglesDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed {
            destination.onConfirmClicked(viewModel.getEventToggles())
            close()
        },
        onDismissClicked = dropUnlessResumed(block = dismiss),
        onToggleTypeChanged = viewModel::setEventToggleType,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun EventTogglesDialog(
    uiState: EventTogglesUiState?,
    onSaveClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onToggleTypeChanged: (eventId: Identifier, type: ToggleEvent.ToggleType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_events_toggle),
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

            uiState.sections.isEmpty() -> EmptyListContent(
                title = stringResource(R.string.message_empty_screen_event_title),
                description = stringResource(R.string.message_empty_screen_event_desc),
            )

            else -> LazyColumn {
                uiState.sections.forEach { section ->
                    item(key = section.title) {
                        ListHeader(title = stringResource(section.title), modifier = Modifier.animateItem())
                    }

                    itemsIndexed(section.items, key = { _, item -> item.eventId.listKey }) { index, item ->
                        Column(modifier = Modifier.animateItem()) {
                            if (index > 0) HorizontalDivider()
                            EventToggleListItem(
                                item = item,
                                onToggleTypeChanged = { type -> onToggleTypeChanged(item.eventId, type) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventToggleListItem(
    item: EventToggleUiItem,
    onToggleTypeChanged: (ToggleEvent.ToggleType?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
            .padding(horizontal = KlickrTheme.spacing.l),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = KlickrTheme.typography.listItemTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EventCount(
                    icon = item.conditionIcon,
                    iconDescription = stringResource(R.string.content_desc_conditions_count),
                    text = item.conditionsCount,
                )
                EventCount(
                    icon = R.drawable.ic_action_click,
                    iconDescription = stringResource(R.string.content_desc_actions_count),
                    text = item.actionsCount,
                )
            }
        }

        SegmentedButtons(
            items = toggleTypeButtonItems,
            selectedIndex = item.toggleType.toButtonIndex(),
            onSelectionChange = { index -> onToggleTypeChanged(index.toToggleType()) },
            selectionRequired = false,
        )
    }
}

@Composable
private fun EventCount(
    @DrawableRes icon: Int,
    iconDescription: String,
    text: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(icon), contentDescription = iconDescription)
        Text(
            text = text,
            style = KlickrTheme.typography.listItemDescription,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@ScreenPreviews
@Composable
private fun EventTogglesDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        EventTogglesDialog(
            uiState = EventTogglesUiState(
                sections = listOf(
                    EventTogglesSection(
                        title = R.string.list_header_image_events,
                        items = listOf(
                            EventToggleUiItem(
                                eventId = Identifier(id = 1L),
                                name = "Collect the daily reward",
                                actionsCount = "3",
                                conditionsCount = "1",
                                conditionIcon = R.drawable.ic_condition,
                                toggleType = ToggleEvent.ToggleType.ENABLE,
                            ),
                            EventToggleUiItem(
                                eventId = Identifier(id = 2L),
                                name = "Close the popup",
                                actionsCount = "1",
                                conditionsCount = "2",
                                conditionIcon = R.drawable.ic_condition,
                                toggleType = null,
                            ),
                        ),
                    ),
                    EventTogglesSection(
                        title = R.string.list_header_trigger_events,
                        items = listOf(
                            EventToggleUiItem(
                                eventId = Identifier(id = 3L),
                                name = "Timer trigger",
                                actionsCount = "2",
                                conditionsCount = "1",
                                conditionIcon = R.drawable.ic_trigger_condition,
                                toggleType = ToggleEvent.ToggleType.DISABLE,
                            ),
                        ),
                    ),
                ),
            ),
            onSaveClicked = {},
            onDismissClicked = {},
            onToggleTypeChanged = { _, _ -> },
        )
    }
}
