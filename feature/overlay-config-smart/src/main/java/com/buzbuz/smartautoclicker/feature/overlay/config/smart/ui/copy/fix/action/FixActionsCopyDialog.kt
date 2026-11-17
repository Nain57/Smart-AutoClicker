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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action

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
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.legacy.previewActionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent.EventTogglesDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.ScreenConditionSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.FixCopyDialog
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.FixCopyItemCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Fixes the missing references of actions being copied into the edited event. The event edition must be started
 * before pushing it. Push it over the copy dialog, as the user goes back to it if the fix is dismissed.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param actionsToCopy the copied actions.
 * @param onFixConfirmed called with the fixed copies once all references are valid, after closing the dialog.
 */
internal class FixActionsCopyDestination(
    val actionsToCopy: List<Action>,
    val onFixConfirmed: (List<Action>) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.FIX_ACTIONS_COPY
}

@Composable
internal fun FixActionsCopyScreen(
    backStack: OverlayBackStack,
    destination: FixActionsCopyDestination,
    viewModel: FixActionsCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    FixActionsCopyDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onSaveClicked = dropUnlessResumed {
            if (uiState?.canBeCopied != true) return@dropUnlessResumed

            close()
            destination.onFixConfirmed(viewModel.getFixedActionsToCopy())
        },
        onMissingReferenceClicked = { actionId, reference ->
            backStack.pushMissingReferenceReplacement(viewModel, actionId, reference)
        },
    )
}

private fun OverlayBackStack.pushMissingReferenceReplacement(
    viewModel: FixActionsCopyViewModel,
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
                onCounterSelected = { counterName -> viewModel.updateCounter(actionId, reference, counterName) },
            ),
            displayOverCurrent = true,
        )
    }
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun FixActionsCopyDialog(
    uiState: FixActionsCopyUiState?,
    onDismissClicked: () -> Unit,
    onSaveClicked: () -> Unit,
    onMissingReferenceClicked: (actionId: Identifier, reference: MissingCopyReference) -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemTypeColor = colorResource(R.color.event_actions_color)

    FixCopyDialog(
        items = uiState?.items,
        canBeCopied = uiState?.canBeCopied == true,
        itemKey = { item -> item.uiAction.id.listKey },
        onDismissClicked = onDismissClicked,
        onSaveClicked = onSaveClicked,
        modifier = modifier,
    ) { item ->
        FixCopyItemCard(
            icon = item.uiAction.icon,
            name = item.uiAction.name,
            missingReferences = item.missingReferences,
            itemTypeColor = itemTypeColor,
            onMissingReferenceClicked = { reference -> onMissingReferenceClicked(item.uiAction.id, reference) },
            modifier = Modifier.animateItem(),
        )
    }
}

@ScreenPreviews
@Composable
private fun FixActionsCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        FixActionsCopyDialog(
            uiState = FixActionsCopyUiState(
                items = listOf(
                    FixActionCopyItem(
                        uiAction = previewActionItem(id = 1, name = "Wait for the popup", isInError = false),
                        missingReferences = emptyList(),
                    ),
                    FixActionCopyItem(
                        uiAction = previewActionItem(id = 2, name = "Click on the button", isInError = true),
                        missingReferences = listOf(
                            MissingCopyReference.ScreenConditionReference(
                                name = "Button image",
                                conditionId = Identifier(id = 10L),
                            ),
                            MissingCopyReference.CounterReference(name = "Loop count"),
                        ),
                    ),
                ),
                canBeCopied = false,
            ),
            onDismissClicked = {},
            onSaveClicked = {},
            onMissingReferenceClicked = { _, _ -> },
        )
    }
}
