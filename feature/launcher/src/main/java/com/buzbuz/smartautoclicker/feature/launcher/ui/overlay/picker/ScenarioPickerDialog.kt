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
package com.buzbuz.smartautoclicker.feature.launcher.ui.overlay.picker

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.ScenarioRef
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SearchDialogTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.FirstItemChangedEffect
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.ScenarioGrid
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewDumbScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewSmartScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewSortItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item

import kotlinx.coroutines.launch

/**
 * Pick-only list of the scenarios, displayed over the overlay. Pushed through the [ScenarioPickerNavigatorImpl].
 *
 * The overlay windows are not restored after a process death, holding the callbacks in the destination is safe.
 * Each callback is called once the picker is closed, and at most one of them is called.
 *
 * @param currentScenario the scenario loaded in the overlay, highlighted in the list.
 * @param onPicked called with the scenario picked by the user, never the current one.
 * @param onDismissed called when the picker is closed without picking another scenario.
 */
internal class ScenarioPickerDestination(
    val currentScenario: ScenarioRef,
    val onPicked: (ScenarioRef) -> Unit,
    val onDismissed: () -> Unit,
) : DialogDestination

@Composable
internal fun ScenarioPickerScreen(
    backStack: OverlayBackStack,
    destination: ScenarioPickerDestination,
    viewModel: ScenarioPickerViewModel = viewModel(),
) {
    LaunchedEffect(viewModel, destination) { viewModel.setCurrentScenario(destination.currentScenario) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }
    val dismiss: () -> Unit = {
        close()
        destination.onDismissed()
    }

    BackHandler(onBack = dismiss)

    ScenarioPickerDialog(
        uiState = uiState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onDismissClick = dropUnlessResumed(block = dismiss),
        onScenarioClick = { item ->
            when (val result = viewModel.getPickResult(item)) {
                is ScenarioPickResult.Picked -> {
                    close()
                    destination.onPicked(result.scenario)
                }
                ScenarioPickResult.Dismissed -> dismiss()
            }
        },
        onSortTypeClick = viewModel::updateSortType,
        onSmartChipClick = viewModel::updateSmartVisible,
        onDumbChipClick = viewModel::updateDumbVisible,
        onSortOrderClick = viewModel::updateSortOrder,
    )
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param onScenarioClick called with the clicked scenario, ignored if the dialog isn't resumed.
 */
@Composable
internal fun ScenarioPickerDialog(
    uiState: ScenarioPickerUiState?,
    onSearchQueryChange: (String) -> Unit,
    onDismissClick: () -> Unit,
    onScenarioClick: (Item.ScenarioItem) -> Unit,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyStaggeredGridState()
    val fastScrollerState = rememberFastScrollerState(gridState)
    val coroutineScope = rememberCoroutineScope()

    FirstItemChangedEffect(
        items = uiState?.listContent,
        gridState = gridState,
        onSortRowShown = {
            coroutineScope.launch {
                // The grid ignores requestScrollToItem if it is scrolled with its first item still visible
                if (gridState.canScrollBackward) {
                    withFrameNanos {}
                    gridState.scrollToItem(0)
                }
            }
        },
    )

    DialogScaffold(
        topBar = {
            SearchDialogTopBar(
                title = stringResource(R.string.activity_scenario_title),
                searchHint = stringResource(R.string.search_hint_scenario_picker),
                onSearchQueryChange = onSearchQueryChange,
                onDismissClick = onDismissClick,
            )
        },
        modifier = modifier,
        minHeight = KlickrTheme.dimensions.dialogNavigationMinHeight,
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@DialogScaffold
        }

        ScenarioGrid(
            items = uiState.listContent,
            gridState = gridState,
            fastScrollerState = fastScrollerState,
            contentPadding = PaddingValues(),
            bottomPadding = KlickrTheme.spacing.l,
            onSortTypeClick = onSortTypeClick,
            onSmartChipClick = onSmartChipClick,
            onDumbChipClick = onDumbChipClick,
            onSortOrderClick = onSortOrderClick,
        ) { item, position, itemModifier ->
            ScenarioPickRow(
                item = item,
                position = position,
                onClick = dropUnlessResumed { onScenarioClick(item) },
                modifier = itemModifier,
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun ScenarioPickerDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            ScenarioPickerDialog(
                uiState = ScenarioPickerUiState(
                    listContent = listOf(
                        previewSortItem(),
                        previewSmartScenarioItem(id = 1, tileSlot = 1, highlighted = true),
                        previewDumbScenarioItem(id = 2),
                        previewSmartScenarioItem(id = 3, name = "Auto-collect farm"),
                        previewDumbScenarioItem(id = 4, name = "Swipe test"),
                    ),
                ),
                onSearchQueryChange = {},
                onDismissClick = {},
                onScenarioClick = {},
                onSortTypeClick = {},
                onSmartChipClick = {},
                onDumbChipClick = {},
                onSortOrderClick = {},
            )
        }
    }
}
