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

import android.text.format.DateUtils
import android.text.format.Formatter

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.feature.backup.R

/** A file size with the unit and the digits of the current locale: "14 MB". */
@Composable
internal fun fileSizeText(sizeBytes: Long): String =
    Formatter.formatShortFileSize(LocalContext.current, sizeBytes)

/**
 * The creation date and the size of a backup file, as "Created 28 Nov · 21 MB". The year is shown when it isn't the
 * current one. Each part is omitted when unknown, null if both are.
 */
@Composable
internal fun backupFileDetailsText(file: BackupFileInfo): String? {
    val context = LocalContext.current
    val created = file.createdAtMs?.let { createdAtMs ->
        stringResource(
            R.string.backup_file_created,
            DateUtils.formatDateTime(context, createdAtMs, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH),
        )
    }
    val size = file.sizeBytes?.let { fileSizeText(it) }

    return when {
        created != null && size != null -> stringResource(R.string.backup_file_details, created, size)
        else -> created ?: size
    }
}

/**
 * The folder of a backup file, as "Documents › Klickr".
 *
 * @param location the folder path relative to its storage volume, separated by '/'. Empty for the volume root.
 */
@Composable
internal fun fileLocationText(location: String): String =
    if (location.isEmpty()) stringResource(R.string.backup_file_location_root)
    else location.split('/').filter { it.isNotEmpty() }.joinToString(separator = LOCATION_SEPARATOR)

private const val LOCATION_SEPARATOR = " › "
