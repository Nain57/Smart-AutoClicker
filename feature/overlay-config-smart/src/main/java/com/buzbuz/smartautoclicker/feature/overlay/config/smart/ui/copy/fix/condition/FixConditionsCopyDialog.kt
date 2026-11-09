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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition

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
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.FixCopyDialog
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.FixCopyItemCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Fixes the missing references of conditions being copied into the edited event. The event edition must be started
 * before pushing it. Push it over the copy dialog, as the user goes back to it if the fix is dismissed.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param conditionsToCopy the copied conditions.
 * @param onFixConfirmed called with the fixed copies once all references are valid, after closing the dialog.
 */
internal class FixConditionsCopyDestination(
    val conditionsToCopy: List<Condition>,
    val onFixConfirmed: (List<Condition>) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.FIX_CONDITIONS_COPY
}

@Composable
internal fun FixConditionsCopyScreen(
    backStack: OverlayBackStack,
    destination: FixConditionsCopyDestination,
    viewModel: FixConditionsCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    FixConditionsCopyDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onSaveClicked = dropUnlessResumed {
            if (uiState?.canBeCopied != true) return@dropUnlessResumed

            close()
            destination.onFixConfirmed(viewModel.getFixedConditionsToCopy())
        },
        onMissingReferenceClicked = { conditionId, reference ->
            when (reference) {
                is MissingCopyReference.CounterReference -> backStack.push(
                    CounterSelectionDestination(
                        onCounterSelected = { counterName -> viewModel.updateCounter(conditionId, reference, counterName) },
                    ),
                    displayOverCurrent = true,
                )

                // Conditions can only reference counters
                is MissingCopyReference.EventToggleReference,
                is MissingCopyReference.ScreenConditionReference -> Unit
            }
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun FixConditionsCopyDialog(
    uiState: FixConditionsCopyUiState?,
    onDismissClicked: () -> Unit,
    onSaveClicked: () -> Unit,
    onMissingReferenceClicked: (conditionId: Identifier, reference: MissingCopyReference) -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemTypeColor = colorResource(R.color.event_conditions_color)

    FixCopyDialog(
        items = uiState?.items,
        canBeCopied = uiState?.canBeCopied == true,
        itemKey = { item -> item.id.listKey },
        onDismissClicked = onDismissClicked,
        onSaveClicked = onSaveClicked,
        modifier = modifier,
    ) { item ->
        FixCopyItemCard(
            icon = item.icon,
            name = item.name,
            missingReferences = item.missingReferences,
            itemTypeColor = itemTypeColor,
            onMissingReferenceClicked = { reference -> onMissingReferenceClicked(item.id, reference) },
            modifier = Modifier.animateItem(),
        )
    }
}

@ScreenPreviews
@Composable
private fun FixConditionsCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        FixConditionsCopyDialog(
            uiState = FixConditionsCopyUiState(
                items = listOf(
                    FixConditionCopyItem(
                        id = Identifier(id = 1L),
                        icon = R.drawable.ic_condition_image,
                        name = "Reward button",
                        missingReferences = emptyList(),
                    ),
                    FixConditionCopyItem(
                        id = Identifier(id = 2L),
                        icon = R.drawable.ic_action_change_counter,
                        name = "Enough victories",
                        missingReferences = listOf(MissingCopyReference.CounterReference(name = "Victories")),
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
