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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogDismissIcon
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.BoundedSizeGridCells
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.creation.CounterCreationDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ListBottomPaddingWithFab

/**
 * Selects a counter of the edited scenario, or creates a new one. The scenario edition must be started before pushing
 * it. Push it over the current dialog, as the user goes back to it right after the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param onCounterSelected called with the name of the selected counter, before closing the dialog.
 */
internal class CounterSelectionDestination(
    val onCounterSelected: (String) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.COUNTER_SELECTION
}

@Composable
internal fun CounterSelectionScreen(
    backStack: OverlayBackStack,
    destination: CounterSelectionDestination,
    viewModel: CounterSelectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    CounterSelectionDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onCreateClicked = dropUnlessResumed {
            backStack.push(CounterCreationDestination, displayOverCurrent = true)
        },
        onCounterClicked = { counterName ->
            destination.onCounterSelected(counterName)
            close()
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun CounterSelectionDialog(
    uiState: CounterSelectionUiState?,
    onDismissClicked: () -> Unit,
    onCreateClicked: () -> Unit,
    onCounterClicked: (name: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.generic_counters),
        minHeight = KlickrTheme.dimensions.dialogSelectionMinHeight,
        dismissIcon = DialogDismissIcon.Back,
        onDismissClick = onDismissClicked,
        modifier = modifier,
        floatingActionButton = {
            FabColumn {
                PrimaryFab(
                    icon = R.drawable.ds_ic_add,
                    contentDescription = stringResource(R.string.content_desc_add_button),
                    onClick = onCreateClicked,
                    modifier = Modifier.tutorialMonitored(MonitoredViewType.COUNTER_SELECTION_DIALOG_BUTTON_CREATE),
                )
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
                    columns = BoundedSizeGridCells(minSize = CounterItemMinWidth, maxSize = CounterItemMaxWidth),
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
                    items(uiState.counters, key = { it.counterName }) { item ->
                        CounterSelectionListItem(
                            item = item,
                            onClick = dropUnlessResumed { onCounterClicked(item.counterName) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                FastScroller(
                    state = rememberFastScrollerState(gridState),
                    modifier = Modifier.matchParentSize(),
                    label = { index -> uiState.counters.getOrNull(index)?.counterName },
                )
            }
        }
    }
}

private val CounterItemMinWidth = 240.dp
private val CounterItemMaxWidth = 360.dp

@ScreenPreviews
@Composable
private fun CounterSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            CounterSelectionDialog(
                uiState = CounterSelectionUiState(
                    counters = listOf(
                        CounterSelectionUiItem(counterName = "Lives", counterStartingValueDesc = "Starting value: 3"),
                        CounterSelectionUiItem(counterName = "Retry another game", counterStartingValueDesc = "Starting value: 0"),
                        CounterSelectionUiItem(counterName = "Score", counterStartingValueDesc = "Starting value: 0"),
                        CounterSelectionUiItem(counterName = "Time", counterStartingValueDesc = "Starting value: 0"),
                    ),
                ),
                onDismissClicked = {},
                onCreateClicked = {},
                onCounterClicked = {},
            )
        }
    }
}
