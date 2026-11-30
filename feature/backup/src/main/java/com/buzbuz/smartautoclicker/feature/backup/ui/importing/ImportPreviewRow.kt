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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemSummary
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioTypeAvatar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.dumbScenarioSummaryText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.smartScenarioSummaryText
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.R
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupListRowSpacing
import com.buzbuz.smartautoclicker.feature.backup.ui.common.backupListRowShape

/**
 * A scenario found in the backup: `[type avatar] name, summary and note [rename] [checkbox]`.
 * Importable rows toggle their selection when clicked. The others are greyed, with a note telling why they can't be
 * imported, and no buttons.
 *
 * @param isFirst true for the first row of the list, its top corners are rounded.
 * @param isLast true for the last row of the list, its bottom corners are rounded.
 */
@Composable
internal fun ImportPreviewRow(
    item: ImportPreviewItem,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    onRenameClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = item.name ?: stringResource(R.string.backup_import_unnamed)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = backupListRowShape(isFirst, isLast),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        val rowModifier =
            if (item.isImportable) {
                Modifier.toggleable(value = item.isSelected, role = Role.Checkbox, onValueChange = { onClick() })
            } else {
                Modifier.alpha(NOT_IMPORTABLE_ALPHA)
            }

        Row(
            modifier = rowModifier
                .heightIn(min = RowMinHeight)
                .padding(
                    start = KlickrTheme.spacing.l,
                    end = if (item.isImportable) KlickrTheme.spacing.xs else KlickrTheme.spacing.l,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            ScenarioTypeAvatar(isSmart = item.isSmart, isEmpty = false)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = KlickrTheme.spacing.m),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                item.summary?.let { summary ->
                    Text(
                        text = backupItemSummaryText(summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ImportPreviewRowNote(item = item, modifier = Modifier.padding(top = 2.dp))
            }

            if (item.isImportable) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ActionIconButton(
                        icon = R.drawable.backup_ic_edit,
                        contentDescription = stringResource(R.string.backup_import_rename_desc, name),
                        onClick = onRenameClick,
                    )
                    Checkbox(
                        checked = item.isSelected,
                        onCheckedChange = null,
                        modifier = Modifier.padding(KlickrTheme.spacing.m),
                    )
                }
            }
        }
    }
}

/** The note under the summary: why the scenario can't be imported, or its screen size mismatch. */
@Composable
private fun ImportPreviewRowNote(item: ImportPreviewItem, modifier: Modifier = Modifier) {
    when (item.status) {
        BackupItemStatus.IMPORTABLE ->
            if (item.screenSizeMismatch) ScreenSizeMismatchLabel(modifier = modifier)

        BackupItemStatus.NEWER_VERSION -> ScenarioRowNote(
            icon = R.drawable.backup_ic_error,
            text = stringResource(R.string.backup_import_newer_version),
            color = MaterialTheme.colorScheme.error,
            modifier = modifier,
        )

        BackupItemStatus.DAMAGED -> ScenarioRowNote(
            icon = R.drawable.backup_ic_error,
            text = stringResource(R.string.backup_import_damaged),
            color = MaterialTheme.colorScheme.error,
            modifier = modifier,
        )
    }
}

@Composable
private fun backupItemSummaryText(summary: BackupItemSummary): String =
    when (summary) {
        is BackupItemSummary.Smart -> smartScenarioSummaryText(summary.eventCount, summary.groupCount)
        is BackupItemSummary.Dumb ->
            dumbScenarioSummaryText(summary.actionCount, summary.repeatCount.takeUnless { summary.isRepeatInfinite })
    }

private val RowMinHeight = 72.dp
private const val NOT_IMPORTABLE_ALPHA = 0.6f

@ComponentPreviews
@Composable
private fun ImportPreviewRowPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(BackupListRowSpacing),
            ) {
                val items = previewImportItems()
                items.forEachIndexed { index, item ->
                    ImportPreviewRow(
                        item = item,
                        isFirst = index == 0,
                        isLast = index == items.lastIndex,
                        onClick = {},
                        onRenameClick = {},
                    )
                }
            }
        }
    }
}

internal fun previewImportItems(): List<ImportPreviewItem> = listOf(
    previewImportItem(1, "Auto quest", BackupItemSummary.Smart(4, 2), screenSizeMismatch = true),
    previewImportItem(2, "Farm loop", BackupItemSummary.Smart(9, 4), isSelected = false),
    previewImportItem(3, "Fishing", BackupItemSummary.Dumb(2, 20, false), isSmart = false),
    previewImportItem(4, "Raid helper", null, status = BackupItemStatus.NEWER_VERSION),
    previewImportItem(5, null, null, status = BackupItemStatus.DAMAGED),
)

private fun previewImportItem(
    id: Long,
    name: String?,
    summary: BackupItemSummary?,
    isSmart: Boolean = true,
    status: BackupItemStatus = BackupItemStatus.IMPORTABLE,
    isSelected: Boolean = status == BackupItemStatus.IMPORTABLE,
    screenSizeMismatch: Boolean = false,
): ImportPreviewItem =
    ImportPreviewItem(
        key = ScenarioKey(if (isSmart) ScenarioKey.Type.SMART else ScenarioKey.Type.DUMB, id),
        name = name,
        summary = summary,
        status = status,
        screenSizeMismatch = screenSizeMismatch,
        isSelected = isSelected,
        isRenamed = false,
    )
