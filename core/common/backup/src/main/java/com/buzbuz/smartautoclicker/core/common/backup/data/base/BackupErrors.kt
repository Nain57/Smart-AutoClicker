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
package com.buzbuz.smartautoclicker.core.common.backup.data.base

import android.system.ErrnoException
import android.system.OsConstants

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError

import java.io.IOException

/** Thrown when a file of the application data directory can't be written during an import. */
internal class AppDataWriteException(val error: BackupError, cause: Throwable) : IOException(cause)

/** @return the [BackupError] for an exception thrown while writing a file. */
internal fun Throwable.toWriteError(): BackupError = when {
    this is SecurityException -> BackupError.PERMISSION_LOST
    isNoSpaceError() -> BackupError.NO_SPACE
    else -> BackupError.WRITE_FAILED
}

// Free space can't be queried for a SAF document: the only way to know is the errno of the failed write.
private fun Throwable.isNoSpaceError(): Boolean =
    generateSequence(this) { it.cause }.any { throwable ->
        (throwable is ErrnoException && throwable.errno == OsConstants.ENOSPC)
                || throwable.message?.contains("ENOSPC") == true
    }
