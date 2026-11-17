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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * Selects the change of state of each group and event of the scenario. The action edition must be started before pushing it,
 * the toggles are created for the edited action. Push it over the current dialog, as the user goes back to it right
 * after the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param scenarioGroups the groups that can be toggled, in the scenario order.
 * @param scenarioEvents the events that can be toggled. Only the events of [scenarioGroups] are displayed.
 * @param eventToggles the current toggles of the action.
 * @param onConfirmClicked called with the new toggles of the action, before closing the dialog.
 * @param onDismissed called when the dialog is closed without confirmation.
 */
internal class EventTogglesDestination(
    val scenarioGroups: List<EventGroup>,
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
        onGroupToggleTypeChanged = viewModel::setGroupToggleType,
        onGroupExpandedChanged = viewModel::setGroupExpanded,
        onEventToggleTypeChanged = viewModel::setEventToggleType,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun EventTogglesDialog(
    uiState: EventTogglesUiState?,
    onSaveClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onGroupToggleTypeChanged: (groupId: Identifier, type: ToggleEvent.ToggleType?) -> Unit,
    onGroupExpandedChanged: (groupId: Identifier, expanded: Boolean) -> Unit,
    onEventToggleTypeChanged: (eventId: Identifier, type: ToggleEvent.ToggleType?) -> Unit,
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

            uiState.groups.isEmpty() -> EmptyListContent(
                title = stringResource(R.string.message_empty_screen_event_title),
                description = stringResource(R.string.message_empty_screen_event_desc),
            )

            else -> GroupToggleTree(
                groups = uiState.groups,
                isLocked = false,
                onGroupToggleTypeChanged = onGroupToggleTypeChanged,
                onGroupExpandedChanged = onGroupExpandedChanged,
                onEventToggleTypeChanged = onEventToggleTypeChanged,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(KlickrTheme.spacing.l),
            )
        }
    }
}

/** @param enabled false when the state of the event is decided elsewhere: the row is drawn muted, and can't be changed. */
@Composable
internal fun EventToggleListItem(
    item: EventToggleUiItem,
    onToggleTypeChanged: (ToggleEvent.ToggleType?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val textColor =
        if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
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
                color = textColor,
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
                    color = textColor,
                )
                EventCount(
                    icon = R.drawable.ic_action_click,
                    iconDescription = stringResource(R.string.content_desc_actions_count),
                    text = item.actionsCount,
                    color = textColor,
                )
            }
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

@Composable
private fun EventCount(
    @DrawableRes icon: Int,
    iconDescription: String,
    text: String,
    color: Color,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(icon), contentDescription = iconDescription, tint = color)
        Text(
            text = text,
            style = KlickrTheme.typography.listItemDescription,
            color = color,
        )
    }
}

@ScreenPreviews
@Composable
private fun EventTogglesDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        EventTogglesDialog(
            uiState = EventTogglesUiState(
                groups = listOf(
                    previewGroup(1L, "Farming", isExpanded = false, ToggleEvent.ToggleType.DISABLE, eventsCount = 2,
                        eventTypes = listOf(ToggleEvent.ToggleType.ENABLE), hiddenChanges = 1),
                    previewGroup(2L, "Combat", isExpanded = true, null, eventsCount = 2,
                        eventTypes = listOf(null, ToggleEvent.ToggleType.TOGGLE)),
                ),
            ),
            onSaveClicked = {},
            onDismissClicked = {},
            onGroupToggleTypeChanged = { _, _ -> },
            onGroupExpandedChanged = { _, _ -> },
            onEventToggleTypeChanged = { _, _ -> },
        )
    }
}
