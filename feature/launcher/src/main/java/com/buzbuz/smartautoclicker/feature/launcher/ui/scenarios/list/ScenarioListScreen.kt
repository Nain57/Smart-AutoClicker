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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.node.Ref
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.getScenarioSection
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.scenarioSectionText
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.dialogs.DeleteScenarioDialog
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.dialogs.ImportExportDialog
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.GridCell
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioBackupHint
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioRow
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioRowPosition
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioSortHeader
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.getFirstRows
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.getLastRows
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewDumbScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewEmptySmartScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewEventGroups
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewSmartScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewSortItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.BackupRequest
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.util.TimeZone
import kotlin.time.Duration.Companion.days

/**
 * Displays the list of scenarios, letting the user start, create, rename, copy, delete and backup them.
 * The navigation to the other screens is delegated to the caller.
 */
@Composable
fun ScenarioListScreen(
    onStartScenario: (Item.ScenarioItem) -> Unit,
    onCreateScenario: () -> Unit,
    onCopyScenario: (Item.ScenarioItem) -> Unit,
    onRenameScenario: (Item.ScenarioItem) -> Unit,
    onTileClicked: (Item.ScenarioItem) -> Unit,
    onBackupRequested: (BackupRequest) -> Unit,
    onConditionMigrationRequired: () -> Unit,
    onTutorialsClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    viewModel: ScenarioListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    TileUnboundSnackbarEffect(
        unboundTile = uiState?.unboundTile,
        snackbarHostState = snackbarHostState,
        onUndo = viewModel::undoTileUnbind,
        onDismissed = viewModel::dismissTileUnbind,
    )
    val currentOnConditionMigrationRequired by rememberUpdatedState(onConditionMigrationRequired)

    val needsConditionMigration = uiState?.needsConditionMigration == true
    LaunchedEffect(needsConditionMigration) {
        if (needsConditionMigration) currentOnConditionMigrationRequired()
    }

    BackHandler(enabled = uiState?.type == ScenarioListUiState.Type.SEARCH, onBack = viewModel::stopSearch)
    BackHandler(enabled = uiState?.type == ScenarioListUiState.Type.EXPORT, onBack = viewModel::cancelExport)

    ScenarioList(
        uiState = uiState,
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
        onBackupSelectionClick = viewModel::toggleScenarioSelectionForBackup,
        onRenameClick = onRenameScenario,
        onCopyClick = onCopyScenario,
        onTileClick = { item -> if (item.tileSlot == null) onTileClicked(item) else viewModel.unbindTile(item) },
        onDeleteClick = viewModel::requestScenarioDeletion,
        onSortTypeClick = viewModel::updateSortType,
        onSmartChipClick = viewModel::updateSmartVisible,
        onDumbChipClick = viewModel::updateDumbVisible,
        onSortOrderClick = viewModel::updateSortOrder,
        snackbarHostState = snackbarHostState,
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
    onExpandCollapseClick: (Item.ScenarioItem) -> Unit,
    onBackupSelectionClick: (Item.ScenarioItem) -> Unit,
    onRenameClick: (Item.ScenarioItem) -> Unit,
    onCopyClick: (Item.ScenarioItem) -> Unit,
    onTileClick: (Item.ScenarioItem) -> Unit,
    onDeleteClick: (Item.ScenarioItem) -> Unit,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val fabScrollConnection = remember { HideOnScrollConnection() }
    val gridState = rememberLazyStaggeredGridState()
    val fastScrollerState = rememberFastScrollerState(gridState)

    val coroutineScope = rememberCoroutineScope()

    // Only a nested scroll shows again what a swipe has hidden
    suspend fun showBars() {
        fabScrollConnection.show()
        scrollBehavior.state.contentOffset = 0f
        animate(initialValue = scrollBehavior.state.heightOffset, targetValue = 0f) { heightOffset, _ ->
            scrollBehavior.state.heightOffset = heightOffset
        }
    }

    LaunchedEffect(fastScrollerState, scrollBehavior.state) {
        snapshotFlow { fastScrollerState.isDragged }.drop(1).collectLatest { isDragged ->
            if (!isDragged && !gridState.canScrollBackward) showBars()
        }
    }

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
                showBars()
            }
        },
    )

    Scaffold(
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .nestedScroll(fabScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                        fabScrollConnection.isVisible && !fastScrollerState.isDragged,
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

            else -> ScenarioGrid(
                items = uiState.listContent,
                gridState = gridState,
                fastScrollerState = fastScrollerState,
                contentPadding = contentPadding,
                onStartClick = onStartClick,
                onExpandCollapseClick = onExpandCollapseClick,
                onBackupSelectionClick = onBackupSelectionClick,
                onRenameClick = onRenameClick,
                onCopyClick = onCopyClick,
                onTileClick = onTileClick,
                onDeleteClick = onDeleteClick,
                onSortTypeClick = onSortTypeClick,
                onSmartChipClick = onSmartChipClick,
                onDumbChipClick = onDumbChipClick,
                onSortOrderClick = onSortOrderClick,
            )
        }
    }
}

/** Tells the user that a tile was removed, letting them restore it. A new removal replaces the message. */
@Composable
private fun TileUnboundSnackbarEffect(
    unboundTile: TileBinding?,
    snackbarHostState: SnackbarHostState,
    onUndo: (TileBinding) -> Unit,
    onDismissed: (TileBinding) -> Unit,
) {
    val message = unboundTile?.let { stringResource(R.string.message_tile_removed, it.slot) }
    val undoLabel = stringResource(R.string.button_undo)
    val currentOnUndo by rememberUpdatedState(onUndo)
    val currentOnDismissed by rememberUpdatedState(onDismissed)

    LaunchedEffect(unboundTile) {
        if (unboundTile == null || message == null) return@LaunchedEffect

        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Long,
        )
        when (result) {
            SnackbarResult.ActionPerformed -> currentOnUndo(unboundTile)
            SnackbarResult.Dismissed -> currentOnDismissed(unboundTile)
        }
    }
}

/**
 * Stays at the top of the list when its first item changes, and notifies when the sort row comes back (search closed).
 * By default, the grid keeps its first visible row in place and the items inserted above it can't be seen.
 */
@Composable
private fun FirstItemChangedEffect(
    items: List<Item>?,
    gridState: LazyStaggeredGridState,
    onSortRowShown: () -> Unit,
) {
    val previousItems = remember { Ref<List<Item>>() }

    SideEffect {
        val previous = previousItems.value
        previousItems.value = items

        // Nothing to do once loaded: the scroll position might have been restored
        if (previous == null || items == null) return@SideEffect

        val firstItem = items.firstOrNull()
        if (firstItem?.key == previous.firstOrNull()?.key) return@SideEffect

        if (!gridState.canScrollBackward) gridState.requestScrollToItem(0)
        if (firstItem is Item.SortItem) onSortRowShown()
    }
}

@Composable
private fun ScenarioGrid(
    items: List<Item>,
    gridState: LazyStaggeredGridState,
    fastScrollerState: FastScrollerState,
    contentPadding: PaddingValues,
    onStartClick: (Item.ScenarioItem) -> Unit,
    onExpandCollapseClick: (Item.ScenarioItem) -> Unit,
    onBackupSelectionClick: (Item.ScenarioItem) -> Unit,
    onRenameClick: (Item.ScenarioItem) -> Unit,
    onCopyClick: (Item.ScenarioItem) -> Unit,
    onTileClick: (Item.ScenarioItem) -> Unit,
    onDeleteClick: (Item.ScenarioItem) -> Unit,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The touch target of the chips is taller than them
    val listTopPadding = if (items.firstOrNull() is Item.SortItem) KlickrTheme.spacing.xs else KlickrTheme.spacing.s

    val layoutDirection = LocalLayoutDirection.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
            )
    ) {
        val columnCount = getColumnCount(maxWidth - KlickrTheme.spacing.l * 2)
        val firstScenarioIndex = items.indexOfFirst { item -> item is Item.ScenarioItem }
        val firstRows = getFirstRows(firstScenarioIndex, columnCount)
        val lastRows by rememberLastRows(gridState, firstScenarioIndex, items.lastIndex, columnCount)

        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(columnCount),
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = PaddingValues(
                start = KlickrTheme.spacing.l,
                end = KlickrTheme.spacing.l,
                top = contentPadding.calculateTopPadding() + listTopPadding,
                bottom = contentPadding.calculateBottomPadding() + ListBottomPadding,
            ),
            verticalItemSpacing = RowSpacing,
            horizontalArrangement = Arrangement.spacedBy(ColumnSpacing),
        ) {
            itemsIndexed(
                items = items,
                key = { _, item -> item.key },
                contentType = { _, item -> item::class },
                span = { _, item ->
                    if (item is Item.ScenarioItem) StaggeredGridItemSpan.SingleLane
                    else StaggeredGridItemSpan.FullLine
                },
            ) { index, item ->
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

                    Item.BackupHint -> ScenarioBackupHint(modifier = itemModifier)

                    is Item.ScenarioItem -> ScenarioRow(
                        item = item,
                        position = ScenarioRowPosition(isFirst = index in firstRows, isLast = index in lastRows),
                        onStartClick = dropUnlessResumed { onStartClick(item) },
                        onExpandCollapseClick = { onExpandCollapseClick(item) },
                        onBackupSelectionClick = { onBackupSelectionClick(item) },
                        onRenameClick = dropUnlessResumed { onRenameClick(item) },
                        onCopyClick = dropUnlessResumed { onCopyClick(item) },
                        onTileClick = dropUnlessResumed { onTileClick(item) },
                        onDeleteClick = { onDeleteClick(item) },
                        modifier = itemModifier,
                    )
                }
            }
        }

        FastScroller(
            state = fastScrollerState,
            label = { index -> scenarioSectionLabel(items, index.coerceAtLeast(firstScenarioIndex)) },
            modifier = Modifier.padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
        )
    }
}

/** @return the section of the scenario at [index], null if the list isn't sorted. */
@Composable
private fun scenarioSectionLabel(items: List<Item>, index: Int): String? {
    val sortItem = items.firstOrNull() as? Item.SortItem ?: return null
    val scenarioItem = items.getOrNull(index) as? Item.ScenarioItem ?: return null
    val locale = LocalConfiguration.current.locales[0]

    return scenarioSectionText(
        getScenarioSection(
            sortType = sortItem.sortType,
            item = scenarioItem,
            now = System.currentTimeMillis(),
            timeZone = TimeZone.getDefault(),
            locale = locale,
        )
    )
}

@Composable
private fun rememberLastRows(
    gridState: LazyStaggeredGridState,
    firstScenarioIndex: Int,
    lastIndex: Int,
    columnCount: Int,
): State<Set<Int>> =
    remember(gridState, firstScenarioIndex, lastIndex, columnCount) {
        derivedStateOf {
            getLastRows(
                visibleCells = gridState.layoutInfo.visibleItemsInfo.map { GridCell(index = it.index, lane = it.lane) },
                firstScenarioIndex = firstScenarioIndex,
                lastIndex = lastIndex,
                columnCount = columnCount,
            )
        }
    }

/** Same result as [StaggeredGridCells.Adaptive], but the position of the rows depends on it. */
private fun getColumnCount(availableWidth: Dp): Int =
    ((availableWidth + ColumnSpacing) / (ColumnMinWidth + ColumnSpacing)).toInt().coerceAtLeast(1)

/** Hides the floating action button when the list is scrolled down, as the View HideBottomViewOnScrollBehavior. */
private class HideOnScrollConnection : NestedScrollConnection {

    var isVisible by mutableStateOf(true)
        private set

    fun show() {
        isVisible = true
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y < -1f) isVisible = false
        else if (available.y > 1f) isVisible = true
        return Offset.Zero
    }
}

private val ColumnMinWidth = 360.dp
private val ColumnSpacing = 12.dp
private val RowSpacing = 3.dp
/** Space below the last item, so the floating action button doesn't hide it. */
private val ListBottomPadding = 88.dp

private class ScenarioListPreviewProvider : PreviewParameterProvider<ScenarioListUiState> {

    override val values: Sequence<ScenarioListUiState> = sequenceOf(
        previewUiState(
            previewSortItem(),
            previewSmartScenarioItem(id = 1, tileSlot = 1, expanded = true),
            previewDumbScenarioItem(id = 2),
            previewSmartScenarioItem(
                id = 3,
                name = "Auto-collect farm",
                groups = previewEventGroups("Harvest" to 4, "Replant" to 2),
                lastStart = 3.days,
                startCount = 57,
            ),
            previewDumbScenarioItem(
                id = 4,
                name = "Swipe test",
                clickCount = 0,
                swipeCount = 4,
                pauseCount = 0,
                repeatCount = null,
                maxDurationMin = null,
                lastStart = 8.days,
                startCount = 9,
            ),
            previewSmartScenarioItem(
                id = 5,
                name = "Dungeon farming — event week (x2 drops)",
                groups = previewEventGroups("Dungeon" to 3),
                lastStart = null,
                startCount = 0,
            ),
            previewEmptySmartScenarioItem(id = 6),
        ),
        previewUiState(
            previewSortItem(),
            previewSmartScenarioItem(id = 1, tileSlot = 1, expanded = true),
        ),
        previewUiState(
            previewSortItem(isReversed = true),
            Item.BackupHint,
            previewSmartScenarioItem(id = 1, tileSlot = 1, backupSelection = true),
            previewDumbScenarioItem(id = 2, backupSelection = false),
            previewSmartScenarioItem(
                id = 3,
                name = "Dungeon farming — event week (x2 drops)",
                groups = previewEventGroups("Dungeon" to 3),
                lastStart = null,
                startCount = 0,
                backupSelection = true,
            ),
            type = ScenarioListUiState.Type.EXPORT,
        ),
    )

    private fun previewUiState(
        vararg items: Item,
        type: ScenarioListUiState.Type = ScenarioListUiState.Type.SELECTION,
    ): ScenarioListUiState =
        ScenarioListUiState(
            type = type,
            isSearchAvailable = true,
            canExport = type == ScenarioListUiState.Type.EXPORT,
            listContent = items.toList(),
            dialog = null,
            needsConditionMigration = false,
        )
}

@ScreenPreviews
@Composable
private fun ScenarioListPreview(
    @PreviewParameter(ScenarioListPreviewProvider::class) uiState: ScenarioListUiState,
) {
    KlickrTheme(dynamicColor = false) {
        ScenarioList(
            uiState = uiState,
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
            onBackupSelectionClick = {},
            onRenameClick = {},
            onCopyClick = {},
            onTileClick = {},
            onDeleteClick = {},
            onSortTypeClick = {},
            onSmartChipClick = {},
            onDumbChipClick = {},
            onSortOrderClick = {},
        )
    }
}
