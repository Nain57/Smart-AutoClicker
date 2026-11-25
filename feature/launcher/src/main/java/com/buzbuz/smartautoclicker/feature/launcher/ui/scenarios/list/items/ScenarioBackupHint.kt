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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.R

/** Tells the user how to select the scenarios to backup. */
@Composable
internal fun ScenarioBackupHint(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.message_backup_select_scenarios),
        modifier = modifier.padding(
            start = KlickrTheme.spacing.xs,
            end = KlickrTheme.spacing.xs,
            bottom = KlickrTheme.spacing.s,
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@ComponentPreviews
@Composable
private fun ScenarioBackupHintPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ScenarioBackupHint(modifier = Modifier.fillMaxWidth())
        }
    }
}
