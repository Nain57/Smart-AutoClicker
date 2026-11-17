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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.eventchildren

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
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
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.legacy.previewActionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent.EventTogglesDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.ScreenConditionSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.FixCopyDialog
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.FixCopyItemCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action.FixActionCopyItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition.FixConditionCopyItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Fixes the missing references of all the conditions and actions of an event being copied into the edited scenario.
 * No event edition must be running, as one is started for the event toggles selection. Push it over the events copy
 * fix dialog, as the user goes back to it if the fix is dismissed.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param resultingEventList the events of the scenario once the copy is saved.
 * @param eventToCopy the copied event to fix.
 * @param onFixConfirmed called with the fixed event once all references are valid, after closing the dialog.
 */
internal class FixEventChildrenCopyDestination(
    val resultingEventList: List<Event>,
    val eventToCopy: Event,
    val onFixConfirmed: (Event) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.FIX_EVENT_CHILDREN_COPY
}

@Composable
internal fun FixEventChildrenCopyScreen(
    backStack: OverlayBackStack,
    destination: FixEventChildrenCopyDestination,
    viewModel: FixEventChildrenCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    FixEventChildrenCopyDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onSaveClicked = dropUnlessResumed {
            if (uiState?.canBeCopied != true) return@dropUnlessResumed

            close()
            destination.onFixConfirmed(viewModel.getFixedEventToCopy())
        },
        onConditionMissingReferenceClicked = { conditionId, reference ->
            when (reference) {
                is MissingCopyReference.CounterReference -> backStack.push(
                    CounterSelectionDestination(
                        onCounterSelected = { counterName ->
                            viewModel.updateConditionCounter(conditionId, reference, counterName)
                        },
                    ),
                    displayOverCurrent = true,
                )

                // Conditions can only reference counters
                is MissingCopyReference.EventToggleReference,
                is MissingCopyReference.ScreenConditionReference -> Unit
            }
        },
        onActionMissingReferenceClicked = { actionId, reference ->
            backStack.pushActionMissingReferenceReplacement(viewModel, actionId, reference)
        },
    )
}

private fun OverlayBackStack.pushActionMissingReferenceReplacement(
    viewModel: FixEventChildrenCopyViewModel,
    actionId: Identifier,
    reference: MissingCopyReference,
) {
    when (reference) {
        is MissingCopyReference.EventToggleReference -> {
            val action = viewModel.startEventTogglesEdition(actionId) ?: return
            push(
                EventTogglesDestination(
                    scenarioGroups = viewModel.getScenarioGroups(),
                    scenarioEvents = viewModel.getScenarioEvents(),
                    eventToggles = action.eventToggles,
                    onConfirmClicked = { toggles -> viewModel.updateEventToggles(actionId, toggles) },
                    onDismissed = viewModel::cancelEventTogglesEdition,
                ),
                displayOverCurrent = true,
            )
        }

        is MissingCopyReference.ScreenConditionReference -> push(
            ScreenConditionSelectionDestination(
                conditions = viewModel.getScreenConditionReplacementCandidates(),
                onConditionSelected = { condition -> viewModel.updateScreenCondition(actionId, reference, condition) },
            ),
            displayOverCurrent = true,
        )

        is MissingCopyReference.CounterReference -> push(
            CounterSelectionDestination(
                onCounterSelected = { counterName -> viewModel.updateActionCounter(actionId, reference, counterName) },
            ),
            displayOverCurrent = true,
        )
    }
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun FixEventChildrenCopyDialog(
    uiState: FixEventChildrenCopyUiState?,
    onDismissClicked: () -> Unit,
    onSaveClicked: () -> Unit,
    onConditionMissingReferenceClicked: (conditionId: Identifier, reference: MissingCopyReference) -> Unit,
    onActionMissingReferenceClicked: (actionId: Identifier, reference: MissingCopyReference) -> Unit,
    modifier: Modifier = Modifier,
) {
    val conditionTypeColor = colorResource(R.color.event_conditions_color)
    val actionTypeColor = colorResource(R.color.event_actions_color)

    FixCopyDialog(
        items = uiState?.items,
        canBeCopied = uiState?.canBeCopied == true,
        itemKey = { item -> item.listKey },
        onDismissClicked = onDismissClicked,
        onSaveClicked = onSaveClicked,
        modifier = modifier,
    ) { item ->
        when (item) {
            is FixEventChildCopyItem.Condition -> FixCopyItemCard(
                icon = item.item.icon,
                name = item.item.name,
                missingReferences = item.item.missingReferences,
                itemTypeColor = conditionTypeColor,
                onMissingReferenceClicked = { reference -> onConditionMissingReferenceClicked(item.item.id, reference) },
                modifier = Modifier.animateItem(),
            )

            is FixEventChildCopyItem.Action -> FixCopyItemCard(
                icon = item.item.uiAction.icon,
                name = item.item.uiAction.name,
                missingReferences = item.item.missingReferences,
                itemTypeColor = actionTypeColor,
                onMissingReferenceClicked = { reference ->
                    onActionMissingReferenceClicked(item.item.uiAction.id, reference)
                },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

/** Conditions and actions are stored in different tables, their ids can be the same. */
private val FixEventChildCopyItem.listKey: String
    get() = when (this) {
        is FixEventChildCopyItem.Condition -> "condition/${item.id.listKey}"
        is FixEventChildCopyItem.Action -> "action/${item.uiAction.id.listKey}"
    }

@ScreenPreviews
@Composable
private fun FixEventChildrenCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        FixEventChildrenCopyDialog(
            uiState = FixEventChildrenCopyUiState(
                items = listOf(
                    FixEventChildCopyItem.Condition(
                        FixConditionCopyItem(
                            id = Identifier(id = 1L),
                            icon = R.drawable.ic_action_change_counter,
                            name = "Enough victories",
                            missingReferences = listOf(MissingCopyReference.CounterReference(name = "Victories")),
                        ),
                    ),
                    FixEventChildCopyItem.Action(
                        FixActionCopyItem(
                            uiAction = previewActionItem(id = 1, name = "Wait for the popup", isInError = false),
                            missingReferences = emptyList(),
                        ),
                    ),
                    FixEventChildCopyItem.Action(
                        FixActionCopyItem(
                            uiAction = previewActionItem(id = 2, name = "Toggle the events", isInError = true),
                            missingReferences = listOf(MissingCopyReference.EventToggleReference(name = "Popup event")),
                        ),
                    ),
                ),
                canBeCopied = false,
            ),
            onDismissClicked = {},
            onSaveClicked = {},
            onConditionMissingReferenceClicked = { _, _ -> },
            onActionMissingReferenceClicked = { _, _ -> },
        )
    }
}
