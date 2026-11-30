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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioTypeAvatar
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.R
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupListRowSpacing
import com.buzbuz.smartautoclicker.feature.backup.ui.common.backupListRowShape

/**
 * A selected scenario during and after the import: `[type avatar] name and screen size label [status]`.
 *
 * @param isFirst true for the first row of the list, its top corners are rounded.
 * @param isLast true for the last row of the list, its bottom corners are rounded.
 */
@Composable
internal fun ImportProgressRow(
    row: ImportStatusRow,
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = backupListRowShape(isFirst, isLast),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = RowMinHeight)
                .padding(horizontal = KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            ScenarioTypeAvatar(isSmart = row.isSmart, isEmpty = false)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = KlickrTheme.spacing.s),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (row.screenSizeMismatch) ScreenSizeMismatchLabel()
            }
            ImportStatusText(status = row.status)
        }
    }
}

/** "Waiting", "Importing…", "✓ Imported" or "Not imported". */
@Composable
private fun ImportStatusText(status: ImportStatus) {
    val (textRes, color) = when (status) {
        ImportStatus.WAITING -> R.string.backup_import_status_waiting to MaterialTheme.colorScheme.onSurfaceVariant
        ImportStatus.IMPORTING -> R.string.backup_import_status_importing to MaterialTheme.colorScheme.onSurfaceVariant
        ImportStatus.IMPORTED -> R.string.backup_import_status_imported to MaterialTheme.colorScheme.primary
        ImportStatus.FAILED -> R.string.backup_import_status_failed to MaterialTheme.colorScheme.error
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (status == ImportStatus.IMPORTED) {
            Icon(
                painter = painterResource(R.drawable.backup_ic_check),
                contentDescription = null,
                modifier = Modifier.size(StatusIconSize),
                tint = color,
            )
        }
        Text(text = stringResource(textRes), style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

private val RowMinHeight = 60.dp
private val StatusIconSize = 18.dp

@ComponentPreviews
@Composable
private fun ImportProgressRowPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(BackupListRowSpacing),
            ) {
                val rows = previewImportRows(ImportStatus.IMPORTED, ImportStatus.IMPORTING, ImportStatus.WAITING) +
                        ImportStatusRow(ScenarioKey(ScenarioKey.Type.SMART, 4), "Raid", ImportStatus.FAILED, false)
                rows.forEachIndexed { index, row ->
                    ImportProgressRow(row = row, isFirst = index == 0, isLast = index == rows.lastIndex)
                }
            }
        }
    }
}

internal fun previewImportRows(
    vararg statuses: ImportStatus,
    screenSizeMismatch: Boolean = false,
): List<ImportStatusRow> = listOf(
    ImportStatusRow(ScenarioKey(ScenarioKey.Type.SMART, 1), "Auto quest", statuses[0], screenSizeMismatch),
    ImportStatusRow(ScenarioKey(ScenarioKey.Type.SMART, 2), "Farm loop", statuses[1], false),
    ImportStatusRow(ScenarioKey(ScenarioKey.Type.DUMB, 3), "Fishing", statuses[2], false),
)
