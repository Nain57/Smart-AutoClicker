/*
 * Copyright (C) 2025 Kevin Buzeau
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

import com.buzbuz.smartautoclicker.core.base.FILE_EXTENSION_JSON
import com.buzbuz.smartautoclicker.core.bitmaps.CONDITION_FILE_EXTENSION
import com.buzbuz.smartautoclicker.core.bitmaps.CONDITION_FILE_PREFIX
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioWithActions


/** File extension for all scenario backup files. */
private const val SCENARIO_BACKUP_FILE_EXTENSION = FILE_EXTENSION_JSON

/**
 * File extension for all image condition backup files.
 * Note that before 3.3.7, condition files format was raw pixels and didn't have a file extension.
 */

private const val CONDITION_BACKUP_EXTENSION = CONDITION_FILE_EXTENSION

/** Prefix for all files in a Dumb Scenario backup. */
private const val DUMB_SCENARIO_BACKUP_FILE_PREFIX = "dumb-"



/** Get the name of the backup folder containing all backup files for dumb scenario. */
internal fun DumbScenarioWithActions.backupFolderName(): String =
    "$DUMB_SCENARIO_BACKUP_FILE_PREFIX${scenario.id}"

/** Get the name of the backup file containing the dumb scenario data. */
internal fun DumbScenarioWithActions.scenarioBackupFileName(): String =
    "${scenario.id}$SCENARIO_BACKUP_FILE_EXTENSION"

/**
 * Regex matching a condition file into its folder in a backup archive.
 * Will match any file like "scenarioId/dumb-scenarioId.json".
 */
internal const val DUMB_SCENARIO_BACKUP_MATCH_REGEX =
    """$DUMB_SCENARIO_BACKUP_FILE_PREFIX[0-9]+/[0-9]+$SCENARIO_BACKUP_FILE_EXTENSION"""



/** Get the name of the backup folder containing all backup files for smart scenario. */
internal fun SmartBackupScenario.backupFolderName(): String =
    "$scenarioId"

/** Get the name of the backup file containing the smart scenario data. */
internal fun SmartBackupScenario.scenarioBackupFileName(): String =
    "$scenarioId$SCENARIO_BACKUP_FILE_EXTENSION"

/**
 * Regex matching a smart scenario json file from its folder in a backup archive.
 * Will match any file like "scenarioId/scenarioId.json".
 */
internal const val SMART_SCENARIO_BACKUP_MATCH_REGEX =
    """[0-9]+/[0-9]+$SCENARIO_BACKUP_FILE_EXTENSION"""

/**
 * Regex matching a condition file into its folder in a backup archive.
 * Will match any file like "scenarioId/Condition_randomNumber.png".
 */
internal const val CONDITION_BACKUP_MATCH_REGEX =
    """[0-9]+/$CONDITION_FILE_PREFIX-?[0-9]+$CONDITION_BACKUP_EXTENSION"""

/**
 * Regex matching a legacy condition file into its folder in a backup archive.
 * Will match any file like "scenarioId/Condition_randomNumber".
 */
internal const val LEGACY_CONDITION_BACKUP_MATCH_REGEX =
    """[0-9]+/$CONDITION_FILE_PREFIX-?[0-9]+"""


private val SMART_SCENARIO_JSON_ENTRY_REGEX = """([0-9]+)/[0-9]+\$SCENARIO_BACKUP_FILE_EXTENSION""".toRegex()
private val DUMB_SCENARIO_JSON_ENTRY_REGEX =
    """$DUMB_SCENARIO_BACKUP_FILE_PREFIX([0-9]+)/[0-9]+\$SCENARIO_BACKUP_FILE_EXTENSION""".toRegex()
private val CONDITION_ENTRY_REGEX = CONDITION_BACKUP_MATCH_REGEX.toRegex()
private val LEGACY_CONDITION_ENTRY_REGEX = LEGACY_CONDITION_BACKUP_MATCH_REGEX.toRegex()

/** @return the key of the scenario if this entry name is a scenario json, null if not. */
internal fun scenarioJsonEntryKey(entryName: String): ScenarioKey? {
    SMART_SCENARIO_JSON_ENTRY_REGEX.matchEntire(entryName)?.let { match ->
        return match.groupValues[1].toLongOrNull()?.let { ScenarioKey(ScenarioKey.Type.SMART, it) }
    }
    DUMB_SCENARIO_JSON_ENTRY_REGEX.matchEntire(entryName)?.let { match ->
        return match.groupValues[1].toLongOrNull()?.let { ScenarioKey(ScenarioKey.Type.DUMB, it) }
    }
    return null
}

internal fun isConditionImageEntry(entryName: String): Boolean =
    entryName.matches(CONDITION_ENTRY_REGEX) || entryName.matches(LEGACY_CONDITION_ENTRY_REGEX)

/** Get the name of the backup folder containing all backup files for the scenario with this key. */
internal fun ScenarioKey.backupFolderName(): String = when (type) {
    ScenarioKey.Type.SMART -> "$id"
    ScenarioKey.Type.DUMB -> "$DUMB_SCENARIO_BACKUP_FILE_PREFIX$id"
}

/** Get the name of the backup file containing the data of the scenario with this key. */
internal fun ScenarioKey.scenarioBackupFileName(): String =
    "$id$SCENARIO_BACKUP_FILE_EXTENSION"
