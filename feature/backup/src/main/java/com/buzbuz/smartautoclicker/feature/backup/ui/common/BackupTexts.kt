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

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.feature.backup.R

/** A file size with the unit and the digits of the current locale: "14 MB". */
@Composable
internal fun fileSizeText(sizeBytes: Long): String =
    Formatter.formatShortFileSize(LocalContext.current, sizeBytes)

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
