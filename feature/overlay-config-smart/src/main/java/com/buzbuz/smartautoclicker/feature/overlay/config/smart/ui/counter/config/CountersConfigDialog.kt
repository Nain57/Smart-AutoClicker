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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.config

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogDismissIcon
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogButton
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.creation.CounterCreationDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.reference.CounterReferenceDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.reference.CounterReferencesType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ListBottomPaddingWithFab

/** The counters of the edited scenario. The scenario edition must be started before pushing it. */
internal data object CountersConfigDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.COUNTERS_CONFIG
}

@Composable
internal fun CountersConfigScreen(
    backStack: OverlayBackStack,
    viewModel: CountersConfigViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val onBack: () -> Unit = {
        if (viewModel.isReplacing()) viewModel.cancelReplacement()
        else backStack.popUpTo(inclusive = true) { it === CountersConfigDestination }
    }

    BackHandler(onBack = onBack)

    CountersConfigDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = onBack),
        onCreateClicked = dropUnlessResumed {
            backStack.push(CounterCreationDestination, displayOverCurrent = true)
        },
        onCounterClicked = viewModel::onCounterClicked,
        onExpandCollapseClicked = viewModel::onExpandCollapseClicked,
        onStartingValueChanged = viewModel::setStartingValue,
        onWrittenByClicked = { name -> backStack.pushCounterReferences(name, CounterReferencesType.WRITE) },
        onReadByClicked = { name -> backStack.pushCounterReferences(name, CounterReferencesType.READ) },
        onDeleteClicked = { item ->
            if (item.isReferenced) viewModel.selectForReplacement(item.name)
            else backStack.pushDeleteConfirmationAlert { viewModel.deleteCounter(item.name) }
        },
        onCancelReplacementClicked = viewModel::cancelReplacement,
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun CountersConfigDialog(
    uiState: CountersConfigUiState?,
    onDismissClicked: () -> Unit,
    onCreateClicked: () -> Unit,
    onCounterClicked: (name: String) -> Unit,
    onExpandCollapseClicked: (name: String) -> Unit,
    onStartingValueChanged: (name: String, value: String) -> Unit,
    onWrittenByClicked: (name: String) -> Unit,
    onReadByClicked: (name: String) -> Unit,
    onDeleteClicked: (CounterUiItem) -> Unit,
    onCancelReplacementClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_counters_config),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        minHeight = KlickrTheme.dimensions.dialogNavigationMinHeight,
        dismissIcon = DialogDismissIcon.Back,
        floatingActionButton = {
            if (uiState?.isReplacing == false) {
                FabColumn {
                    PrimaryFab(
                        icon = R.drawable.ds_ic_add,
                        contentDescription = stringResource(R.string.content_desc_add_button),
                        onClick = onCreateClicked,
                    )
                }
            }
        },
    ) {
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.counters.isEmpty() -> EmptyListContent(
                title = stringResource(R.string.message_empty_counter_name_list_title),
                description = stringResource(R.string.message_empty_counter_name_list_desc),
            )

            else -> Box(propagateMinConstraints = true) {
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (LocalDialogSizeClass.current.isTwoPanes) 2 else 1),
                    state = gridState,
                    contentPadding = PaddingValues(
                        start = KlickrTheme.spacing.l,
                        end = KlickrTheme.spacing.l,
                        top = KlickrTheme.spacing.l,
                        bottom = ListBottomPaddingWithFab,
                    ),
                    verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
                    horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
                ) {
                    items(uiState.counters, key = { it.name }) { item ->
                        CounterConfigListItem(
                            item = item,
                            interactionsEnabled = !uiState.isReplacing,
                            onClick = { onCounterClicked(item.name) },
                            onExpandCollapseClicked = { onExpandCollapseClicked(item.name) },
                            onStartingValueChanged = { value -> onStartingValueChanged(item.name, value) },
                            onWrittenByClicked = dropUnlessResumed { onWrittenByClicked(item.name) },
                            onReadByClicked = dropUnlessResumed { onReadByClicked(item.name) },
                            onDeleteClicked = dropUnlessResumed { onDeleteClicked(item) },
                            onCancelReplacementClicked = onCancelReplacementClicked,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                FastScroller(
                    state = rememberFastScrollerState(gridState),
                    modifier = Modifier.matchParentSize(),
                    label = { index -> uiState.counters.getOrNull(index)?.name },
                )
            }
        }
    }
}

private fun OverlayBackStack.pushDeleteConfirmationAlert(onConfirmed: () -> Unit) {
    push(
        AlertDialogDestination(
            title = R.string.dialog_overlay_title_warning,
            message = R.string.warning_dialog_message_delete,
            confirmButton = AlertDialogButton(android.R.string.ok, onConfirmed),
            dismissButton = AlertDialogButton(android.R.string.cancel),
        )
    )
}

private fun OverlayBackStack.pushCounterReferences(counterName: String, type: CounterReferencesType) {
    push(CounterReferenceDestination(counterName, type), displayOverCurrent = true)
}

@ScreenPreviews
@Composable
private fun CountersConfigDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            CountersConfigDialog(
                uiState = CountersConfigUiState(
                    counters = listOf(
                        previewCounterItem(name = "Lives", isExpanded = true, isSelectedForReplacement = false),
                        previewCounterItem(name = "Score", isExpanded = false, isSelectedForReplacement = false),
                    ),
                    isReplacing = false,
                ),
                onDismissClicked = {},
                onCreateClicked = {},
                onCounterClicked = {},
                onExpandCollapseClicked = {},
                onStartingValueChanged = { _, _ -> },
                onWrittenByClicked = {},
                onReadByClicked = {},
                onDeleteClicked = {},
                onCancelReplacementClicked = {},
            )
        }
    }
}
