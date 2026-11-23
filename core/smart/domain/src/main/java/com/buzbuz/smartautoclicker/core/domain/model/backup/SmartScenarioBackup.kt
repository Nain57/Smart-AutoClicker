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

import com.buzbuz.smartautoclicker.core.domain.model.scenario.ScenarioContent

/**
 * A smart scenario backup.
 *
 * @param version the version of the backup.
 * @param screenWidth the width of the screen of the device that have generated this backup.
 * @param screenHeight the height of the screen of the device that have generated this backup.
 * @param scenario the scenario being exported/imported.
 */
data class SmartScenarioBackup(
    val version: Int,
    val screenWidth: Int,
    val screenHeight: Int,
    val scenario: SmartBackupScenario,
)

/**
 * A smart scenario in a backup.
 * Instances are only created by a [com.buzbuz.smartautoclicker.core.domain.SmartScenarioBackupCodec], which keeps the stored representation for the export.
 */
interface SmartBackupScenario {

    /** The database identifier of the scenario on the device that has created it. */
    val scenarioId: Long

    /** The paths of the image condition files used by this scenario, relative to the app data directory. */
    val imageConditionPaths: Set<String>

    /** The content of the scenario, with temporary identifiers, ready to be inserted as a new scenario. */
    val content: ScenarioContent
}
