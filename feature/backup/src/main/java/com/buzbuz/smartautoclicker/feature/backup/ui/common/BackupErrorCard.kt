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
package com.buzbuz.smartautoclicker.feature.backup.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.R

/** Replaces the progress card when a backup fails: `[error icon] title`, and the [cause] below. */
@Composable
internal fun BackupErrorCard(
    title: String,
    cause: BackupError,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(BackupCardPadding),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            Icon(painter = painterResource(R.drawable.backup_ic_error), contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(text = backupErrorText(cause), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** The explanation of a backup [error], for the user. */
@Composable
internal fun backupErrorText(error: BackupError): String =
    stringResource(
        when (error) {
            BackupError.UNREADABLE -> R.string.backup_error_unreadable
            BackupError.NOT_A_BACKUP -> R.string.backup_error_not_a_backup
            BackupError.WRITE_FAILED -> R.string.backup_error_write_failed
            BackupError.NO_SPACE -> R.string.backup_error_no_space
            BackupError.PERMISSION_LOST -> R.string.backup_error_permission_lost
        }
    )

@ComponentPreviews
@Composable
private fun BackupErrorCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            BackupErrorCard(
                title = "Export failed",
                cause = BackupError.NO_SPACE,
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
