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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SecondaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.broadcast.BroadcastReceivedConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.counter.CounterReachedConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.selection.TriggerConditionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.selection.TriggerConditionTypeSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.timer.TimerReachedConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.condition.ConditionCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ListBottomPaddingWithFab
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/** The trigger conditions of the edited event. The event edition must be started before pushing it. */
internal data object TriggerConditionListDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.TRIGGER_CONDITION_LIST
}

@Composable
internal fun TriggerConditionListScreen(
    backStack: OverlayBackStack,
    viewModel: TriggerConditionListViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === TriggerConditionListDestination } }

    BackHandler(onBack = close)

    TriggerConditionListDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onCreateClicked = dropUnlessResumed {
            backStack.pushTriggerConditionTypeSelection(
                createCondition = { type -> viewModel.createNewTriggerCondition(context, type) },
                startConditionEdition = viewModel::startConditionEdition,
            )
        },
        onCopyClicked = dropUnlessResumed { backStack.pushTriggerConditionCopy(viewModel::startConditionEdition) },
        onConditionClicked = { id ->
            viewModel.getCondition(id)?.let { condition ->
                backStack.pushTriggerConditionConfig(condition, viewModel::startConditionEdition)
            }
        },
    )
}

/**
 * @param createCondition creates a condition of the selected type with the default values.
 * @param startConditionEdition starts the edition of the created condition, before its configuration.
 */
private fun OverlayBackStack.pushTriggerConditionTypeSelection(
    createCondition: (TriggerConditionType) -> TriggerCondition,
    startConditionEdition: (TriggerCondition) -> Unit,
) {
    push(
        TriggerConditionTypeSelectionDestination { type ->
            pushTriggerConditionConfig(createCondition(type), startConditionEdition)
        }
    )
}

/** Push the trigger conditions copy, and open the configuration of the copied condition if there is a single one. */
private fun OverlayBackStack.pushTriggerConditionCopy(startConditionEdition: (TriggerCondition) -> Unit) {
    push(
        ConditionCopyDestination(requestTriggerConditions = true) { copiedConditions ->
            (copiedConditions.singleOrNull() as? TriggerCondition)?.let { condition ->
                pushTriggerConditionConfig(condition, startConditionEdition)
            }
        }
    )
}

/**
 * Start the edition of [condition] and open its configuration dialog, hiding this one. The configuration dialog ends
 * the edition: the condition is either saved, deleted or discarded once closed.
 */
private fun OverlayBackStack.pushTriggerConditionConfig(
    condition: TriggerCondition,
    startConditionEdition: (TriggerCondition) -> Unit,
) {
    startConditionEdition(condition)
    push(
        when (condition) {
            is TriggerCondition.OnBroadcastReceived -> BroadcastReceivedConditionDestination
            is TriggerCondition.OnCounterCountReached -> CounterReachedConditionDestination
            is TriggerCondition.OnTimerReached -> TimerReachedConditionDestination
        }
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun TriggerConditionListDialog(
    uiState: TriggerConditionListUiState?,
    onDismissClicked: () -> Unit,
    onCreateClicked: () -> Unit,
    onCopyClicked: () -> Unit,
    onConditionClicked: (id: Identifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_trigger_event),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        minHeight = KlickrTheme.dimensions.dialogNavigationMinHeight,
        dismissButtonModifier = Modifier
            .tutorialMonitored(MonitoredViewType.TRIGGER_CONDITION_LIST_DIALOG_BUTTON_CLOSE),
        floatingActionButton = {
            FabColumn(
                secondary =
                    if (uiState?.isCopyVisible == true) {
                        {
                            SecondaryFab(
                                icon = R.drawable.ds_ic_copy,
                                contentDescription = stringResource(R.string.content_desc_copy_button),
                                onClick = onCopyClicked,
                            )
                        }
                    } else null,
            ) {
                PrimaryFab(
                    icon = R.drawable.ds_ic_add,
                    contentDescription = stringResource(R.string.content_desc_add_button),
                    onClick = onCreateClicked,
                    modifier = Modifier
                        .tutorialMonitored(MonitoredViewType.TRIGGER_CONDITION_LIST_DIALOG_BUTTON_CREATE),
                )
            }
        },
    ) {
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.conditions.isEmpty() -> EmptyListContent(
                title = stringResource(R.string.message_empty_trigger_condition_list_title),
                description = stringResource(R.string.message_empty_trigger_condition_list_desc),
            )

            else -> LazyColumn(contentPadding = PaddingValues(bottom = ListBottomPaddingWithFab)) {
                itemsIndexed(uiState.conditions, key = { _, item -> item.id.listKey }) { index, item ->
                    Column(modifier = Modifier.animateItem()) {
                        if (index > 0) HorizontalDivider()
                        TriggerConditionListItem(
                            item = item,
                            onClick = dropUnlessResumed { onConditionClicked(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun TriggerConditionListDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        TriggerConditionListDialog(
            uiState = TriggerConditionListUiState(
                conditions = listOf(
                    previewTriggerConditionItem(id = 1, name = "Every 10 seconds", isInError = false),
                    previewTriggerConditionItem(id = 2, name = "Broadcast", isInError = true),
                ),
                isCopyVisible = true,
            ),
            onDismissClicked = {},
            onCreateClicked = {},
            onCopyClicked = {},
            onConditionClicked = {},
        )
    }
}
