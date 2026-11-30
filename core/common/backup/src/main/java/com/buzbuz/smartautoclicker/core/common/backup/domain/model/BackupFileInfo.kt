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
package com.buzbuz.smartautoclicker.core.common.backup.domain.model

import android.net.Uri

/**
 * Information on a backup file.
 *
 * @param uri the uri of the file.
 * @param name the display name of the file.
 * @param sizeBytes the size of the file, if known.
 * @param createdAtMs the creation time of the backup, if known.
 * @param location the path of the folder containing the file, relative to its storage volume and separated by '/'.
 *   Empty for the volume root, null when it can't be derived from the uri.
 */
data class BackupFileInfo(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long?,
    val createdAtMs: Long?,
    val location: String?,
)
