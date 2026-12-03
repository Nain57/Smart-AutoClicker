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
package com.buzbuz.smartautoclicker.feature.backup.ui.importing

import android.net.Uri

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportStatus
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.countText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.numberText
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.R
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupButtonHeight
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupContentMaxWidth
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupErrorCard
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupFileCard
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupListRowSpacing
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupNote
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupProgressCard
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupSuccessHeader
import com.buzbuz.smartautoclicker.feature.backup.ui.common.LockedScreenEffect
import com.buzbuz.smartautoclicker.feature.backup.ui.common.backupFileDetailsText

/**
 * Reads the backup chosen by the user, lets them choose the scenarios to import, then imports them.
 *
 * @param onNavigateUp leaves the screen before the import.
 * @param onImportFinished leaves the backup screens once the import is over, back to the scenario list.
 */
@Composable
internal fun ImportScreen(
    onNavigateUp: () -> Unit,
    onImportFinished: () -> Unit,
    viewModel: ImportViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val renameDialogState by viewModel.renameDialogState.collectAsStateWithLifecycle()

    val pickBackupFile = rememberBackupFilePicker(onFilePicked = viewModel::changeFile)

    LockedScreenEffect(isLocked = uiState is ImportUiState.Importing)

    val isFinished = uiState is ImportUiState.Imported || uiState is ImportUiState.ImportFailed
    BackHandler(enabled = isFinished, onBack = onImportFinished)

    ImportContent(
        uiState = uiState,
        onBackClick = dropUnlessResumed {
            when (uiState) {
                is ImportUiState.Importing -> Unit
                is ImportUiState.Imported, is ImportUiState.ImportFailed -> onImportFinished()
                else -> onNavigateUp()
            }
        },
        onChangeFileClick = dropUnlessResumed(block = pickBackupFile),
        onSelectAllClick = viewModel::toggleSelectAll,
        onItemClick = viewModel::toggleSelection,
        onRenameClick = viewModel::showRenameDialog,
        onImportClick = viewModel::startImport,
        onDoneClick = dropUnlessResumed(block = onImportFinished),
    )

    renameDialogState?.let { dialogState ->
        RenameScenarioDialog(
            state = dialogState,
            onNameChange = viewModel::updateRenameDialogName,
            onConfirm = viewModel::confirmRename,
            onDismiss = viewModel::dismissRenameDialog,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImportContent(
    uiState: ImportUiState,
    onBackClick: () -> Unit,
    onChangeFileClick: () -> Unit,
    onSelectAllClick: () -> Unit,
    onItemClick: (ImportPreviewItem) -> Unit,
    onRenameClick: (ImportPreviewItem) -> Unit,
    onImportClick: () -> Unit,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            ImportTopBar(
                isBackEnabled = uiState !is ImportUiState.Importing,
                onBackClick = onBackClick,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            when (uiState) {
                is ImportUiState.Preview -> if (uiState.items.isNotEmpty()) {
                    ImportBottomBar(
                        selectedCount = uiState.selectedCount,
                        scenarioCount = uiState.items.size,
                        notImportableCount = uiState.notImportableCount,
                        canImport = uiState.canImport,
                        onImportClick = onImportClick,
                    )
                }

                is ImportUiState.ReadFailed ->
                    ImportActionButton(text = stringResource(R.string.backup_choose_another_file), onClick = onChangeFileClick)

                is ImportUiState.Imported, is ImportUiState.ImportFailed ->
                    ImportActionButton(text = stringResource(R.string.backup_done), onClick = onDoneClick)

                is ImportUiState.Reading, is ImportUiState.Importing -> Unit
            }
        },
    ) { contentPadding ->
        val listState = rememberLazyListState()

        Box(modifier = Modifier.fillMaxSize()) {
            ImportItems(
                uiState = uiState,
                listState = listState,
                contentPadding = contentPadding,
                onChangeFileClick = onChangeFileClick,
                onSelectAllClick = onSelectAllClick,
                onItemClick = onItemClick,
                onRenameClick = onRenameClick,
            )

            FastScroller(
                state = rememberFastScrollerState(listState),
                label = { index -> importPreviewLabel(uiState, index) },
                modifier = Modifier.padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                ),
            )
        }
    }
}

@Composable
private fun ImportItems(
    uiState: ImportUiState,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onChangeFileClick: () -> Unit,
    onSelectAllClick: () -> Unit,
    onItemClick: (ImportPreviewItem) -> Unit,
    onRenameClick: (ImportPreviewItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(
            start = KlickrTheme.spacing.l,
            end = KlickrTheme.spacing.l,
            top = contentPadding.calculateTopPadding() + KlickrTheme.spacing.xs,
            bottom = contentPadding.calculateBottomPadding() + KlickrTheme.spacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(BackupListRowSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        uiState.file?.let { file ->
            item(key = FILE_KEY) {
                BackupFileCard(
                    name = file.name,
                    details = backupFileDetailsText(file),
                    modifier = ListItemModifier.padding(bottom = SectionSpacing),
                    action =
                        if (uiState is ImportUiState.Preview) { { ChangeFileButton(onChangeFileClick) } }
                        else null,
                )
            }
        }

        when (uiState) {
            is ImportUiState.Reading -> item(key = STATE_KEY) {
                BackupProgressCard(
                    title = stringResource(R.string.backup_import_reading),
                    progress = null,
                    progressDescription = stringResource(R.string.backup_import_reading_desc),
                    modifier = ListItemModifier,
                )
            }

            is ImportUiState.ReadFailed -> item(key = STATE_KEY) {
                BackupErrorCard(
                    title = stringResource(R.string.backup_import_read_error_title),
                    cause = uiState.cause,
                    modifier = ListItemModifier,
                )
            }

            is ImportUiState.Preview -> previewItems(uiState, onSelectAllClick, onItemClick, onRenameClick)
            is ImportUiState.Working -> workingItems(uiState)
        }
    }
}

/**
 * The backup isn't sorted, so the bubble shows the name of the scenario at [index], closest one for the other items.
 * Null when the scenarios aren't previewed.
 */
private fun importPreviewLabel(uiState: ImportUiState, index: Int): String? {
    val preview = uiState as? ImportUiState.Preview ?: return null
    if (preview.items.isEmpty()) return null

    // The file card and the count header are before the scenarios
    val firstScenarioIndex = (if (preview.file != null) 1 else 0) + 1
    return preview.items[(index - firstScenarioIndex).coerceIn(preview.items.indices)].name
}

/** Screen 05: the scenarios of the backup, to choose from. */
private fun LazyListScope.previewItems(
    state: ImportUiState.Preview,
    onSelectAllClick: () -> Unit,
    onItemClick: (ImportPreviewItem) -> Unit,
    onRenameClick: (ImportPreviewItem) -> Unit,
) {
    if (state.items.isEmpty()) {
        item(key = STATE_KEY) {
            Surface(
                modifier = ListItemModifier,
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Text(
                    text = stringResource(R.string.backup_import_empty),
                    modifier = Modifier.padding(KlickrTheme.spacing.xl),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    item(key = HEADER_KEY) {
        Row(
            modifier = ListItemModifier.padding(start = KlickrTheme.spacing.xs, bottom = KlickrTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = countText(R.plurals.backup_import_found_count, state.items.size.toLong()),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (state.importableCount > 0) {
                TextButton(onClick = onSelectAllClick) {
                    Text(
                        text = stringResource(
                            if (state.isAllSelected) R.string.backup_import_deselect_all
                            else R.string.backup_import_select_all
                        ),
                    )
                }
            }
        }
    }

    itemsIndexed(items = state.items, key = { _, item -> item.key.toString() }) { index, item ->
        ImportPreviewRow(
            item = item,
            isFirst = index == 0,
            isLast = index == state.items.lastIndex,
            onClick = { onItemClick(item) },
            onRenameClick = { onRenameClick(item) },
            modifier = ListItemModifier,
        )
    }

    if (state.importableCount > 0) {
        item(key = NOTE_KEY) {
            Text(
                text = stringResource(R.string.backup_import_rename_hint),
                modifier = ListItemModifier.padding(
                    start = KlickrTheme.spacing.xs,
                    end = KlickrTheme.spacing.xs,
                    top = KlickrTheme.spacing.m,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Screens 06 and 07: the progress or the result of the import, and the status of each selected scenario. */
private fun LazyListScope.workingItems(state: ImportUiState.Working) {
    item(key = STATE_KEY) {
        val cardModifier = ListItemModifier.padding(bottom = SectionSpacing)
        when (state) {
            is ImportUiState.Importing -> BackupProgressCard(
                title = stringResource(R.string.backup_import_running),
                progress = state.progress,
                progressDescription = stringResource(R.string.backup_import_progress_desc),
                detail = importCurrentText(state.currentName, state.scenarioIndex, state.scenarioCount),
                footer = state.imagesTotal.takeIf { it > 0 }?.let { total ->
                    stringResource(
                        R.string.backup_import_step_images,
                        numberText(state.imagesDone.toLong()),
                        numberText(total.toLong()),
                    )
                },
                modifier = cardModifier,
            )

            is ImportUiState.Imported -> BackupProgressCard(
                title = stringResource(R.string.backup_import_running),
                progress = 1f,
                progressDescription = stringResource(R.string.backup_import_progress_desc),
                detail = importCurrentText(null, state.rows.size, state.rows.size),
                footer = state.imagesTotal.takeIf { it > 0 }?.let { total ->
                    val totalText = numberText(total.toLong())
                    stringResource(R.string.backup_import_done_images, totalText, totalText)
                },
                modifier = cardModifier,
            )

            is ImportUiState.ImportFailed -> BackupErrorCard(
                title = stringResource(R.string.backup_import_error_title),
                cause = state.cause,
                modifier = cardModifier,
            )
        }
    }

    itemsIndexed(items = state.rows, key = { _, row -> row.key.toString() }) { index, row ->
        ImportProgressRow(
            row = row,
            isFirst = index == 0,
            isLast = index == state.rows.lastIndex,
            modifier = ListItemModifier,
        )
    }

    when (state) {
        is ImportUiState.Importing -> item(key = NOTE_KEY) {
            BackupNote(
                icon = R.drawable.backup_ic_info,
                text = stringResource(R.string.backup_keep_open_import),
                modifier = ListItemModifier.padding(
                    start = KlickrTheme.spacing.xs,
                    end = KlickrTheme.spacing.xs,
                    top = KlickrTheme.spacing.l,
                ),
            )
        }

        is ImportUiState.Imported -> item(key = NOTE_KEY) {
            Column(modifier = ListItemModifier.padding(top = KlickrTheme.spacing.xl)) {
                BackupSuccessHeader(
                    title = stringResource(R.string.backup_import_success),
                    subtitle = countText(R.plurals.backup_import_imported_count, state.importedCount.toLong()),
                )
                if (state.hasScreenSizeMismatch) {
                    ScreenSizeWarningCard(modifier = Modifier.padding(top = KlickrTheme.spacing.l))
                }
            }
        }

        is ImportUiState.ImportFailed -> Unit
    }
}

/** "Farm loop · 2 of 3 scenarios", or "2 of 3 scenarios" without a current scenario. */
@Composable
private fun importCurrentText(currentName: String?, scenarioIndex: Int, scenarioCount: Int): String {
    val position = stringResource(
        R.string.backup_import_scenario_position,
        numberText(scenarioIndex.toLong()),
        numberText(scenarioCount.toLong()),
    )

    return if (currentName == null) position
    else stringResource(R.string.backup_import_current, currentName, position)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportTopBar(
    isBackEnabled: Boolean,
    onBackClick: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    TopAppBar(
        title = {
            Text(text = stringResource(R.string.backup_import_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
            ActionIconButton(
                icon = R.drawable.ds_ic_back,
                contentDescription = stringResource(R.string.ds_content_desc_navigate_up),
                onClick = onBackClick,
                enabled = isBackEnabled,
            )
        },
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun ChangeFileButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(text = stringResource(R.string.backup_import_change_file))
    }
}

/** A single filled button at the bottom of the screen. */
@Composable
private fun ImportActionButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(KlickrTheme.spacing.l)
            .widthIn(max = BackupContentMaxWidth)
            .fillMaxWidth()
            .heightIn(min = BackupButtonHeight),
    ) {
        Text(text = text)
    }
}

private val ListItemModifier = Modifier.widthIn(max = BackupContentMaxWidth).fillMaxWidth()
private val SectionSpacing = 12.dp

private const val FILE_KEY = "file"
private const val STATE_KEY = "state"
private const val HEADER_KEY = "header"
private const val NOTE_KEY = "note"

private class ImportContentPreviewProvider : PreviewParameterProvider<ImportUiState> {

    private val file = BackupFileInfo(
        uri = Uri.EMPTY,
        name = "klickr_backup_2026-11-28.zip",
        sizeBytes = 21_000_000,
        createdAtMs = 1_764_331_200_000,
        location = null,
    )

    override val values: Sequence<ImportUiState> = sequenceOf(
        ImportUiState.Reading(file),
        ImportUiState.ReadFailed(file, BackupError.NOT_A_BACKUP),
        ImportUiState.Preview(file, previewImportItems(), selectedCount = 2, importableCount = 3),
        ImportUiState.Preview(file, emptyList(), selectedCount = 0, importableCount = 0),
        ImportUiState.Importing(
            file = file,
            rows = previewImportRows(ImportStatus.IMPORTED, ImportStatus.IMPORTING, ImportStatus.WAITING),
            currentName = "Farm loop",
            scenarioIndex = 2,
            scenarioCount = 3,
            imagesDone = 9,
            imagesTotal = 21,
            progress = 0.45f,
        ),
        ImportUiState.Imported(
            file = file,
            rows = previewImportRows(
                ImportStatus.IMPORTED, ImportStatus.IMPORTED, ImportStatus.IMPORTED,
                screenSizeMismatch = true,
            ),
            importedCount = 3,
            imagesTotal = 21,
            hasScreenSizeMismatch = true,
        ),
        ImportUiState.ImportFailed(
            file = file,
            rows = previewImportRows(ImportStatus.IMPORTED, ImportStatus.FAILED, ImportStatus.WAITING),
            cause = BackupError.NO_SPACE,
        ),
    )
}

@ScreenPreviews
@Composable
private fun ImportContentPreview(@PreviewParameter(ImportContentPreviewProvider::class) uiState: ImportUiState) {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ImportContent(
                uiState = uiState,
                onBackClick = {},
                onChangeFileClick = {},
                onSelectAllClick = {},
                onItemClick = {},
                onRenameClick = {},
                onImportClick = {},
                onDoneClick = {},
            )
        }
    }
}
