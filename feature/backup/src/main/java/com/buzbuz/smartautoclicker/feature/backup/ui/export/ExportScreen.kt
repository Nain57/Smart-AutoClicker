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
package com.buzbuz.smartautoclicker.feature.backup.ui.export

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioFilterSortRow
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.getMostUsedSection
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.getNameSection
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.getRecentSection
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.scenarioSectionText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortSettings
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.backup.R
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupContentMaxWidth
import com.buzbuz.smartautoclicker.feature.backup.ui.common.LockedScreenEffect

import java.util.TimeZone

/**
 * Selection of the scenarios to export, then the export itself, once the user has chosen the backup file.
 *
 * @param onClose leaves the screen: cancels the selection, or closes it once the export is over.
 */
@Composable
internal fun ExportScreen(
    onClose: () -> Unit,
    viewModel: ExportViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val createFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(MIME_TYPE_ZIP),
    ) { uri -> uri?.let(viewModel::startExport) }

    val launchFileCreation = {
        try {
            createFileLauncher.launch(viewModel.getDefaultFileName())
        } catch (_: ActivityNotFoundException) {
            Log.e(TAG, "No application found to create a zip file.")
            Toast.makeText(context, R.string.backup_error_no_zip_app, Toast.LENGTH_LONG).show()
        }
    }

    val isExporting = uiState is ExportUiState.Exporting
    LockedScreenEffect(isLocked = isExporting)

    ExportContent(
        uiState = uiState,
        onCloseClick = dropUnlessResumed { if (!isExporting) onClose() },
        onSelectAllClick = viewModel::toggleSelectAll,
        onItemClick = viewModel::toggleSelection,
        onSortTypeClick = viewModel::updateSortType,
        onSmartChipClick = viewModel::updateSmartVisible,
        onDumbChipClick = viewModel::updateDumbVisible,
        onSortOrderClick = viewModel::updateSortOrder,
        onExportClick = dropUnlessResumed { launchFileCreation() },
        onShareClick = dropUnlessResumed {
            (uiState as? ExportUiState.Exported)?.let { context.shareBackup(it.file.uri) }
        },
        onDoneClick = dropUnlessResumed(block = onClose),
        onRetryClick = dropUnlessResumed {
            viewModel.retry()
            launchFileCreation()
        },
    )
}

/** @param uiState the state of the screen, null while loading. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExportContent(
    uiState: ExportUiState?,
    onCloseClick: () -> Unit,
    onSelectAllClick: () -> Unit,
    onItemClick: (ExportItem) -> Unit,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
    onExportClick: () -> Unit,
    onShareClick: () -> Unit,
    onDoneClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val selection = uiState as? ExportUiState.Selecting

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            ExportTopBar(
                selection = selection,
                isCloseEnabled = uiState !is ExportUiState.Exporting,
                onCloseClick = onCloseClick,
                onSelectAllClick = onSelectAllClick,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            if (selection != null && selection.hasExportableScenarios) {
                ExportBottomBar(
                    selectedCount = selection.selectedCount,
                    sizeEstimateBytes = selection.sizeEstimateBytes,
                    canExport = selection.canExport,
                    onExportClick = onExportClick,
                )
            }
        },
    ) { contentPadding ->
        when (uiState) {
            null -> Box(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            is ExportUiState.Selecting -> ExportSelectionList(
                state = uiState,
                contentPadding = contentPadding,
                onItemClick = onItemClick,
                onSortTypeClick = onSortTypeClick,
                onSmartChipClick = onSmartChipClick,
                onDumbChipClick = onDumbChipClick,
                onSortOrderClick = onSortOrderClick,
            )

            is ExportUiState.Working -> ExportProgressContent(
                state = uiState,
                onShareClick = onShareClick,
                onDoneClick = onDoneClick,
                onRetryClick = onRetryClick,
                modifier = Modifier.padding(contentPadding),
            )
        }
    }
}

@Composable
private fun ExportSelectionList(
    state: ExportUiState.Selecting,
    contentPadding: PaddingValues,
    onItemClick: (ExportItem) -> Unit,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    val sortSettings = state.sortSettings
    val hasSortRow = sortSettings != null && state.hasExportableScenarios

    Box(modifier = Modifier.fillMaxSize()) {
        ExportSelectionItems(
            state = state,
            listState = listState,
            hasSortRow = hasSortRow,
            contentPadding = contentPadding,
            onItemClick = onItemClick,
            onSortTypeClick = onSortTypeClick,
            onSmartChipClick = onSmartChipClick,
            onDumbChipClick = onDumbChipClick,
            onSortOrderClick = onSortOrderClick,
        )

        FastScroller(
            state = rememberFastScrollerState(listState),
            label = { index ->
                val itemIndex = if (hasSortRow) index - 1 else index
                sortSettings?.let { exportSectionLabel(it.type, state.items, itemIndex) }
            },
            modifier = Modifier.padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
        )
    }
}

@Composable
private fun ExportSelectionItems(
    state: ExportUiState.Selecting,
    listState: LazyListState,
    hasSortRow: Boolean,
    contentPadding: PaddingValues,
    onItemClick: (ExportItem) -> Unit,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(
            start = KlickrTheme.spacing.l,
            end = KlickrTheme.spacing.l,
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + KlickrTheme.spacing.l,
        ),
        verticalArrangement = Arrangement.spacedBy(RowSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val sortSettings = state.sortSettings
        if (hasSortRow && sortSettings != null) {
            item(key = SORT_ROW_KEY) {
                ExportSortRow(
                    sortSettings = sortSettings,
                    onSortTypeClick = onSortTypeClick,
                    onSmartChipClick = onSmartChipClick,
                    onDumbChipClick = onDumbChipClick,
                    onSortOrderClick = onSortOrderClick,
                    modifier = ListItemModifier.padding(bottom = KlickrTheme.spacing.s),
                )
            }
        }

        if (state.items.isEmpty()) {
            item(key = EMPTY_KEY) {
                Text(
                    text = stringResource(
                        if (state.hasExportableScenarios) R.string.backup_export_empty_filtered
                        else R.string.backup_export_empty
                    ),
                    modifier = ListItemModifier.padding(KlickrTheme.spacing.xl),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        itemsIndexed(items = state.items, key = { _, item -> item.key }) { index, item ->
            ExportScenarioRow(
                item = item,
                isFirst = index == 0,
                isLast = index == state.items.lastIndex,
                onClick = { onItemClick(item) },
                modifier = ListItemModifier.animateItem(),
            )
        }
    }
}

@Composable
private fun ExportSortRow(
    sortSettings: ScenarioSortSettings,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScenarioFilterSortRow(
        smartVisible = sortSettings.showSmartScenario,
        dumbVisible = sortSettings.showDumbScenario,
        sortOptions = ScenarioSortType.entries,
        selectedSort = sortSettings.type,
        sortTitle = { type -> stringResource(type.titleRes) },
        sortIcon = { type -> type.iconRes },
        isReversed = sortSettings.inverted,
        onSmartVisibleChange = onSmartChipClick,
        onDumbVisibleChange = onDumbChipClick,
        onSortClick = onSortTypeClick,
        onReversedChange = onSortOrderClick,
        modifier = modifier,
    )
}

/** @return the section of the scenario at [index] in the list sorted by [sortType], null if there is none. */
@Composable
private fun exportSectionLabel(sortType: ScenarioSortType, items: List<ExportItem>, index: Int): String? {
    val scenario = items.getOrNull(index.coerceAtLeast(0))?.scenario ?: return null
    val section = when (sortType) {
        ScenarioSortType.NAME -> getNameSection(scenario.name)
        ScenarioSortType.RECENT -> getRecentSection(
            timestamp = scenario.lastStartTimestamp,
            now = System.currentTimeMillis(),
            timeZone = TimeZone.getDefault(),
            locale = LocalConfiguration.current.locales[0],
        )
        ScenarioSortType.MOST_USED -> getMostUsedSection(scenario.startCount)
    }

    return scenarioSectionText(section)
}

private val ScenarioSortType.titleRes: Int
    get() = when (this) {
        ScenarioSortType.NAME -> R.string.ds_scenario_sort_by_name
        ScenarioSortType.RECENT -> R.string.ds_scenario_sort_by_recent
        ScenarioSortType.MOST_USED -> R.string.ds_scenario_sort_by_most_used
    }

private val ScenarioSortType.iconRes: Int
    get() = when (this) {
        ScenarioSortType.NAME -> R.drawable.ds_ic_sort_name
        ScenarioSortType.RECENT -> R.drawable.ds_ic_sort_recent
        ScenarioSortType.MOST_USED -> R.drawable.ds_ic_most_used
    }

/** Open the Android share sheet with the backup file. */
private fun Context.shareBackup(fileUri: Uri) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = MIME_TYPE_ZIP
        putExtra(Intent.EXTRA_STREAM, fileUri)
        clipData = ClipData.newRawUri(null, fileUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    try {
        startActivity(Intent.createChooser(sendIntent, null))
    } catch (_: ActivityNotFoundException) {
        Log.e(TAG, "No application found to share the backup file.")
    }
}

private val ListItemModifier = Modifier.widthIn(max = BackupContentMaxWidth).fillMaxWidth()
private val RowSpacing = 2.dp

private const val SORT_ROW_KEY = "sort"
private const val EMPTY_KEY = "empty"
private const val MIME_TYPE_ZIP = "application/zip"
private const val TAG = "ExportScreen"

private class ExportContentPreviewProvider : PreviewParameterProvider<ExportUiState?> {
    override val values: Sequence<ExportUiState?> = sequenceOf(
        ExportUiState.Selecting(
            sortSettings = ScenarioSortSettings(
                type = ScenarioSortType.NAME,
                inverted = false,
                showSmartScenario = true,
                showDumbScenario = true,
            ),
            items = listOf(
                previewSmartExportItem(id = 1, name = "Auto quest", isSelected = true),
                previewDumbExportItem(id = 2, name = "Close ads", isSelected = false),
                previewSmartExportItem(id = 3, name = "Collect energy", isSelected = true),
                previewDumbExportItem(id = 4, name = "Daily login reward", isSelected = false),
                previewSmartExportItem(id = 5, name = "Farm loop", isSelected = true),
            ),
            hasExportableScenarios = true,
            selectedCount = 3,
            sizeEstimateBytes = 14_000_000,
        ),
        ExportUiState.Selecting(
            sortSettings = null,
            items = emptyList(),
            hasExportableScenarios = false,
            selectedCount = 0,
            sizeEstimateBytes = null,
        ),
        null,
    )
}

@ScreenPreviews
@Composable
private fun ExportContentPreview(@PreviewParameter(ExportContentPreviewProvider::class) uiState: ExportUiState?) {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ExportContent(
                uiState = uiState,
                onCloseClick = {},
                onSelectAllClick = {},
                onItemClick = {},
                onSortTypeClick = {},
                onSmartChipClick = {},
                onDumbChipClick = {},
                onSortOrderClick = {},
                onExportClick = {},
                onShareClick = {},
                onDoneClick = {},
                onRetryClick = {},
            )
        }
    }
}
