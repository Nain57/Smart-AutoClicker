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
package com.buzbuz.smartautoclicker.core.domain.model.backup

/** Result of the decoding of a smart scenario backup. */
sealed interface SmartScenarioBackupDecodeResult {

    /** The backup has been decoded. */
    data class Decoded(val backup: SmartScenarioBackup) : SmartScenarioBackupDecodeResult

    /**
     * The backup has been created by a newer version of the application, and can't be read by this one.
     * @param version the version of the backup.
     * @param scenarioName the name of the scenario, if it can be read.
     */
    data class NewerVersion(val version: Int, val scenarioName: String?) : SmartScenarioBackupDecodeResult

    /**
     * The backup is damaged or from an unsupported old version.
     * @param scenarioName the name of the scenario, if it can be read.
     */
    data class Unreadable(val scenarioName: String?) : SmartScenarioBackupDecodeResult
}

fun SmartScenarioBackupDecodeResult.backupOrNull(): SmartScenarioBackup? =
    (this as? SmartScenarioBackupDecodeResult.Decoded)?.backup
