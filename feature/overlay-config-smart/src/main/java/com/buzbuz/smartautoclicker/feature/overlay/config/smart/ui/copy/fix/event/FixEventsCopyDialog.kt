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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.event

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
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
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.FixCopyDialog
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.eventchildren.FixEventChildrenCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.EventListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Fixes the events being copied into the edited scenario, until they are all complete and only reference reachable
 * items. Push it over the copy dialog, as the user goes back to it if the fix is dismissed.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param eventsToCopy the copied events.
 * @param onFixConfirmed called with the fixed copies once they are all valid, after closing the dialog.
 */
internal class FixEventsCopyDestination(
    val eventsToCopy: List<Event>,
    val onFixConfirmed: (List<Event>) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.FIX_EVENTS_COPY
}

@Composable
internal fun FixEventsCopyScreen(
    backStack: OverlayBackStack,
    destination: FixEventsCopyDestination,
    viewModel: FixEventsCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    FixEventsCopyDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onSaveClicked = dropUnlessResumed {
            if (uiState?.canBeCopied != true) return@dropUnlessResumed

            close()
            destination.onFixConfirmed(viewModel.getFixedEventsToCopy())
        },
        onEventClicked = { item ->
            if (item.isValidForCopy) return@FixEventsCopyDialog

            backStack.push(
                FixEventChildrenCopyDestination(
                    resultingEventList = viewModel.getResultingEventList(),
                    eventToCopy = item.uiEvent.event,
                    onFixConfirmed = viewModel::updateEvent,
                ),
                displayOverCurrent = true,
            )
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun FixEventsCopyDialog(
    uiState: FixEventsCopyUiState?,
    onDismissClicked: () -> Unit,
    onSaveClicked: () -> Unit,
    onEventClicked: (FixEventCopyItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    FixCopyDialog(
        items = uiState?.items,
        canBeCopied = uiState?.canBeCopied == true,
        itemKey = { item -> item.uiEvent.event.id.listKey },
        onDismissClicked = onDismissClicked,
        onSaveClicked = onSaveClicked,
        modifier = modifier,
    ) { item ->
        FixEventCopyCard(
            item = item,
            onClick = { onEventClicked(item) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun FixEventCopyCard(
    item: FixEventCopyItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val validityIcon: @Composable () -> Unit = {
        Icon(
            painter = painterResource(if (item.isValidForCopy) R.drawable.ds_ic_confirm else R.drawable.ic_warning),
            contentDescription = null,
            tint = if (item.isValidForCopy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
    }

    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        when (item) {
            is FixEventCopyItem.Image -> EventListItem(
                name = item.uiEvent.name,
                enabledOnStartText = item.uiEvent.enabledOnStartTextRes,
                enabledOnStartIcon = item.uiEvent.enabledOnStartIconRes,
                actionsCount = item.uiEvent.actionsCountText,
                conditionsCount = item.uiEvent.conditionsCountText,
                conditionIcon = R.drawable.ic_condition,
                haveError = item.uiEvent.haveError,
                onClick = onClick,
                trailingContent = { validityIcon() },
            )

            is FixEventCopyItem.Trigger -> EventListItem(
                name = item.uiEvent.name,
                enabledOnStartText = item.uiEvent.enabledOnStartTextRes,
                enabledOnStartIcon = item.uiEvent.enabledOnStartIconRes,
                actionsCount = item.uiEvent.actionsCountText,
                conditionsCount = item.uiEvent.conditionsCountText,
                conditionIcon = R.drawable.ic_trigger_condition,
                haveError = item.uiEvent.haveError,
                onClick = onClick,
                trailingContent = { validityIcon() },
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun FixEventsCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        FixEventsCopyDialog(
            uiState = FixEventsCopyUiState(
                items = listOf(
                    FixEventCopyItem.Image(
                        uiEvent = ScreenEvent(
                            id = Identifier(id = 1L),
                            scenarioId = Identifier(id = 1L),
                            name = "Collect the daily reward",
                            conditionOperator = 1,
                            priority = 0,
                            keepDetecting = false,
                            cooldownMs = 0,
                        ).toUiImageEvent(inError = false),
                        isValidForCopy = true,
                    ),
                    FixEventCopyItem.Trigger(
                        uiEvent = TriggerEvent(
                            id = Identifier(id = 2L),
                            scenarioId = Identifier(id = 1L),
                            name = "Timer trigger",
                            conditionOperator = 1,
                        ).toUiTriggerEvent(inError = false),
                        isValidForCopy = false,
                    ),
                ),
                canBeCopied = false,
            ),
            onDismissClicked = {},
            onSaveClicked = {},
            onEventClicked = {},
        )
    }
}
