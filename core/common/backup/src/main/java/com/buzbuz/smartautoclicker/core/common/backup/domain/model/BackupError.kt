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

/** The causes of a failed backup read, import or export. */
enum class BackupError {
    /** The file can't be read. */
    UNREADABLE,
    /** The file is not a Klick'r backup. */
    NOT_A_BACKUP,
    /** A file can't be written. */
    WRITE_FAILED,
    /** There is not enough space to write a file. */
    NO_SPACE,
    /** The permission to access the file has been lost. */
    PERMISSION_LOST,
}
