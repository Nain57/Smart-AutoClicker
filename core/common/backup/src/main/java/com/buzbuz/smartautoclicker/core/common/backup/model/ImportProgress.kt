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
package com.buzbuz.smartautoclicker.core.common.backup.model

/**
 * The scenarios to import from a backup.
 *
 * @param keys the keys of the scenarios to import. Non importable scenarios are ignored.
 * @param renames the new names of the scenarios, by key. A blank name keeps the original one.
 */
data class ImportSelection(
    val keys: Set<ScenarioKey>,
    val renames: Map<ScenarioKey, String> = emptyMap(),
)

/** The status of a scenario during an import. */
enum class ImportStatus {
    /** The scenario hasn't been processed yet. */
    WAITING,
    /** The condition images of the scenario are being extracted, or the scenario is being inserted. */
    IMPORTING,
    /** The scenario has been inserted. */
    IMPORTED,
    /** The scenario can't be imported: an image is missing or its insertion has failed. */
    FAILED,
}

/** Progress of the second pass of an import. */
sealed interface ImportProgress {

    /**
     * The import is running.
     *
     * @param currentKey the scenario being imported, null before the first one.
     * @param scenariosDone the number of scenarios imported or failed.
     * @param scenarioCount the number of scenarios to import.
     * @param imagesDone the number of condition images extracted.
     * @param imagesTotal the number of condition images to extract.
     * @param statuses the status of each scenario to import, in the backup order.
     */
    data class Running(
        val currentKey: ScenarioKey?,
        val scenariosDone: Int,
        val scenarioCount: Int,
        val imagesDone: Int,
        val imagesTotal: Int,
        val statuses: Map<ScenarioKey, ImportStatus>,
    ) : ImportProgress

    /**
     * The import is over.
     *
     * @param importedIds the database identifier on this device of each imported scenario, by backup key.
     * @param failedKeys the scenarios that couldn't be imported.
     * @param screenSizeMismatchKeys the imported scenarios created on a device with a different screen size.
     */
    data class Done(
        val importedIds: Map<ScenarioKey, Long>,
        val failedKeys: Set<ScenarioKey>,
        val screenSizeMismatchKeys: Set<ScenarioKey>,
    ) : ImportProgress

    /**
     * The import has stopped on an error. The scenarios imported before it are kept.
     *
     * @param cause the cause of the error.
     * @param importedIds the database identifier on this device of each scenario imported before the error.
     * @param statuses the status of each scenario to import when the error occurred.
     */
    data class Error(
        val cause: BackupError,
        val importedIds: Map<ScenarioKey, Long>,
        val statuses: Map<ScenarioKey, ImportStatus>,
    ) : ImportProgress
}
