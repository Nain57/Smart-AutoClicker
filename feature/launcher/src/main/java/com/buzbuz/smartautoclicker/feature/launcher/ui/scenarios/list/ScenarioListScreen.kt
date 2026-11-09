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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list

import android.graphics.Bitmap

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.dialogs.DeleteScenarioDialog
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.dialogs.ImportExportDialog
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.DumbScenarioCard
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.EmptyScenarioCard
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioSortHeader
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.SmartScenarioCard
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewDumbScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewEmptyScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewSmartScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewSortItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.BackupRequest
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item

/**
 * Displays the list of scenarios, letting the user start, create, copy, delete and backup them.
 * The navigation to the other screens is delegated to the caller.
 */
@Composable
fun ScenarioListScreen(
    onStartScenario: (Item.ScenarioItem) -> Unit,
    onCreateScenario: () -> Unit,
    onCopyScenario: (Item.ScenarioItem.Valid) -> Unit,
    onBackupRequested: (BackupRequest) -> Unit,
    onConditionMigrationRequired: () -> Unit,
    onTutorialsClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    viewModel: ScenarioListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnConditionMigrationRequired by rememberUpdatedState(onConditionMigrationRequired)

    val needsConditionMigration = uiState?.needsConditionMigration == true
    LaunchedEffect(needsConditionMigration) {
        if (needsConditionMigration) currentOnConditionMigrationRequired()
    }

    BackHandler(enabled = uiState?.type == ScenarioListUiState.Type.SEARCH, onBack = viewModel::stopSearch)
    BackHandler(enabled = uiState?.type == ScenarioListUiState.Type.EXPORT, onBack = viewModel::cancelExport)

    ScenarioList(
        uiState = uiState,
        bitmapProvider = viewModel::getConditionBitmap,
        onSearchClick = viewModel::startSearch,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onCloseSearchClick = viewModel::stopSearch,
        onImportExportClick = { viewModel.onImportExportClicked()?.let(onBackupRequested) },
        onCancelExportClick = viewModel::cancelExport,
        onSelectAllClick = viewModel::toggleAllScenarioSelectionForBackup,
        onTutorialsClick = dropUnlessResumed(block = onTutorialsClicked),
        onSettingsClick = dropUnlessResumed(block = onSettingsClicked),
        onCreateClick = dropUnlessResumed(block = onCreateScenario),
        onStartClick = onStartScenario,
        onExpandCollapseClick = viewModel::expandCollapseItem,
        onExportClick = viewModel::toggleScenarioSelectionForBackup,
        onCopyClick = onCopyScenario,
        onDeleteClick = viewModel::requestScenarioDeletion,
        onSortTypeClick = viewModel::updateSortType,
        onSmartChipClick = viewModel::updateSmartVisible,
        onDumbChipClick = viewModel::updateDumbVisible,
        onSortOrderClick = viewModel::updateSortOrder,
    )

    when (val dialog = uiState?.dialog) {
        is ScenarioListUiState.Dialog.DeleteScenario -> DeleteScenarioDialog(
            scenarioName = dialog.item.displayName,
            onConfirm = viewModel::confirmScenarioDeletion,
            onDismiss = viewModel::dismissDialog,
        )

        ScenarioListUiState.Dialog.ImportExport -> ImportExportDialog(
            onImportClick = { onBackupRequested(viewModel.onImportSelected()) },
            onExportClick = viewModel::onExportSelected,
            onDismiss = viewModel::dismissDialog,
        )

        null -> Unit
    }
}

/** @param uiState the state of the list, null while it is loading. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScenarioList(
    uiState: ScenarioListUiState?,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onSearchClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearchClick: () -> Unit,
    onImportExportClick: () -> Unit,
    onCancelExportClick: () -> Unit,
    onSelectAllClick: () -> Unit,
    onTutorialsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCreateClick: () -> Unit,
    onStartClick: (Item.ScenarioItem) -> Unit,
    onExpandCollapseClick: (Item.ScenarioItem.Valid) -> Unit,
    onExportClick: (Item.ScenarioItem.Valid) -> Unit,
    onCopyClick: (Item.ScenarioItem.Valid) -> Unit,
    onDeleteClick: (Item.ScenarioItem) -> Unit,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val fabScrollConnection = remember { HideOnScrollConnection() }

    Scaffold(
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .nestedScroll(fabScrollConnection),
        topBar = {
            ScenarioListTopBar(
                type = uiState?.type ?: ScenarioListUiState.Type.SELECTION,
                isSearchAvailable = uiState?.isSearchAvailable == true,
                canExport = uiState?.canExport == true,
                onSearchClick = onSearchClick,
                onSearchQueryChange = onSearchQueryChange,
                onCloseSearchClick = onCloseSearchClick,
                onImportExportClick = onImportExportClick,
                onCancelExportClick = onCancelExportClick,
                onSelectAllClick = onSelectAllClick,
                onTutorialsClick = onTutorialsClick,
                onSettingsClick = onSettingsClick,
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = uiState != null && uiState.type == ScenarioListUiState.Type.SELECTION && !uiState.isEmpty &&
                        fabScrollConnection.isVisible,
                enter = scaleIn(),
                exit = scaleOut(),
            ) {
                PrimaryFab(
                    icon = R.drawable.ds_ic_add,
                    contentDescription = stringResource(R.string.content_desc_add_scenario),
                    onClick = onCreateClick,
                )
            }
        },
    ) { contentPadding ->
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.isEmpty -> ScenarioListEmptyContent(
                onCreateClick = onCreateClick,
                modifier = Modifier.padding(contentPadding),
            )

            else -> LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(ScenarioCardMinWidth),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = KlickrTheme.spacing.l,
                    end = KlickrTheme.spacing.l,
                    top = contentPadding.calculateTopPadding() + KlickrTheme.spacing.s,
                    bottom = contentPadding.calculateBottomPadding() + ListBottomPadding,
                ),
                verticalItemSpacing = KlickrTheme.spacing.m,
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                items(
                    items = uiState.listContent,
                    key = { item -> item.listKey },
                    contentType = { item -> item::class },
                    span = { item ->
                        if (item is Item.ScenarioItem.Valid) StaggeredGridItemSpan.SingleLane
                        else StaggeredGridItemSpan.FullLine
                    },
                ) { item ->
                    val itemModifier = Modifier.fillMaxWidth().animateItem()

                    when (item) {
                        is Item.SortItem -> ScenarioSortHeader(
                            item = item,
                            onSortTypeClick = onSortTypeClick,
                            onSmartChipClick = onSmartChipClick,
                            onDumbChipClick = onDumbChipClick,
                            onSortOrderClick = onSortOrderClick,
                            modifier = itemModifier,
                        )

                        is Item.ScenarioItem.Empty -> EmptyScenarioCard(
                            item = item,
                            onStartClick = dropUnlessResumed { onStartClick(item) },
                            onDeleteClick = { onDeleteClick(item) },
                            modifier = itemModifier,
                        )

                        is Item.ScenarioItem.Valid.Dumb -> DumbScenarioCard(
                            item = item,
                            onStartClick = dropUnlessResumed { onStartClick(item) },
                            onExpandCollapseClick = { onExpandCollapseClick(item) },
                            onExportClick = { onExportClick(item) },
                            onCopyClick = dropUnlessResumed { onCopyClick(item) },
                            onDeleteClick = { onDeleteClick(item) },
                            modifier = itemModifier,
                        )

                        is Item.ScenarioItem.Valid.Smart -> SmartScenarioCard(
                            item = item,
                            bitmapProvider = bitmapProvider,
                            onStartClick = dropUnlessResumed { onStartClick(item) },
                            onExpandCollapseClick = { onExpandCollapseClick(item) },
                            onExportClick = { onExportClick(item) },
                            onCopyClick = dropUnlessResumed { onCopyClick(item) },
                            onDeleteClick = { onDeleteClick(item) },
                            modifier = itemModifier,
                        )
                    }
                }
            }
        }
    }
}

/** Hides the floating action button when the list is scrolled down, as the View HideBottomViewOnScrollBehavior. */
private class HideOnScrollConnection : NestedScrollConnection {

    var isVisible by mutableStateOf(true)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y < -1f) isVisible = false
        else if (available.y > 1f) isVisible = true
        return Offset.Zero
    }
}

private val Item.listKey: String
    get() = when (this) {
        is Item.SortItem -> "sort"
        is Item.ScenarioItem.Empty.Dumb -> "dumb/${scenario.id.databaseId}"
        is Item.ScenarioItem.Valid.Dumb -> "dumb/${scenario.id.databaseId}"
        is Item.ScenarioItem.Empty.Smart -> "smart/${scenario.id.databaseId}"
        is Item.ScenarioItem.Valid.Smart -> "smart/${scenario.id.databaseId}"
    }

private val ScenarioCardMinWidth = 360.dp
/** Space below the last item, so the floating action button doesn't hide it. */
private val ListBottomPadding = 88.dp

@ScreenPreviews
@Composable
private fun ScenarioListPreview() {
    KlickrTheme(dynamicColor = false) {
        ScenarioList(
            uiState = ScenarioListUiState(
                type = ScenarioListUiState.Type.SELECTION,
                isSearchAvailable = true,
                canExport = false,
                listContent = listOf(
                    previewSortItem(),
                    previewSmartScenarioItem(id = 1, name = "Daily rewards", expanded = true),
                    previewDumbScenarioItem(id = 2, name = "Auto clicker"),
                    previewSmartScenarioItem(id = 3, name = "Farm the dungeon"),
                    previewEmptyScenarioItem(id = 4, name = "New scenario"),
                ),
                dialog = null,
                needsConditionMigration = false,
            ),
            bitmapProvider = { null },
            onSearchClick = {},
            onSearchQueryChange = {},
            onCloseSearchClick = {},
            onImportExportClick = {},
            onCancelExportClick = {},
            onSelectAllClick = {},
            onTutorialsClick = {},
            onSettingsClick = {},
            onCreateClick = {},
            onStartClick = {},
            onExpandCollapseClick = {},
            onExportClick = {},
            onCopyClick = {},
            onDeleteClick = {},
            onSortTypeClick = {},
            onSmartChipClick = {},
            onDumbChipClick = {},
            onSortOrderClick = {},
        )
    }
}
