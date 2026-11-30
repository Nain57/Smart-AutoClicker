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
package com.buzbuz.smartautoclicker.core.domain

import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackupDecodeResult
import java.io.InputStream
import java.io.OutputStream

/**
 * Reads and writes smart scenarios in the backup file format.
 *
 * The format is owned by the storage implementation: it handles the conversion from and to the stored scenarios,
 * as well as the compatibility with backups created by previous versions of the application.
 */
interface SmartScenarioBackupCodec {

    /** The version of the backups produced by [encode]. */
    val version: Int

    /**
     * Get a stored scenario, in order to export it.
     *
     * @param scenarioId the database identifier of the scenario.
     * @return the scenario, or null if it doesn't exist.
     */
    suspend fun getBackupScenario(scenarioId: Long): SmartBackupScenario?

    /**
     * Write a backup.
     *
     * @param backup the backup to write. Its scenario must have been provided by this codec.
     * @param outputStream the stream to write the backup into.
     */
    fun encode(backup: SmartScenarioBackup, outputStream: OutputStream)

    /**
     * Read a backup.
     *
     * A backup from a newer version is never decoded, and a damaged backup never throws: both are reported in the
     * result. Only the errors of the [inputStream] itself are thrown.
     *
     * @param inputStream the stream to read the backup from.
     * @return the result of the decoding.
     */
    fun decode(inputStream: InputStream): SmartScenarioBackupDecodeResult
}
