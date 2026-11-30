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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.countText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.numberText
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.R
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupButtonHeight

/**
 * Bottom bar of the import preview: `selected count, and not importable count [import]`.
 *
 * @param scenarioCount the number of scenarios in the backup, importable or not.
 * @param notImportableCount the number of scenarios that can't be imported, hidden when 0.
 */
@Composable
internal fun ImportBottomBar(
    selectedCount: Int,
    scenarioCount: Int,
    notImportableCount: Int,
    canImport: Boolean,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = BarCornerRadius, topEnd = BarCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(
                        R.string.backup_import_selected_count,
                        numberText(selectedCount.toLong()),
                        numberText(scenarioCount.toLong()),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (notImportableCount > 0) {
                    Text(
                        text = countText(R.plurals.backup_import_not_importable_count, notImportableCount.toLong()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onImportClick,
                modifier = Modifier.heightIn(min = BackupButtonHeight),
                enabled = canImport,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(
                    painter = painterResource(R.drawable.backup_ic_import),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Text(
                    text = stringResource(R.string.backup_import_button),
                    modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                )
            }
        }
    }
}

private val BarCornerRadius = 24.dp

@ComponentPreviews
@Composable
private fun ImportBottomBarPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
                ImportBottomBar(
                    selectedCount = 3,
                    scenarioCount = 4,
                    notImportableCount = 1,
                    canImport = true,
                    onImportClick = {},
                )
                ImportBottomBar(
                    selectedCount = 0,
                    scenarioCount = 2,
                    notImportableCount = 0,
                    canImport = false,
                    onImportClick = {},
                )
            }
        }
    }
}
