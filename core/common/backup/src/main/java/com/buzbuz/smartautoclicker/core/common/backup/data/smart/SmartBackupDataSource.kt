/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.common.backup.data.smart

import android.graphics.Point
import android.util.Log

import com.buzbuz.smartautoclicker.core.common.backup.data.base.CONDITION_BACKUP_MATCH_REGEX
import com.buzbuz.smartautoclicker.core.common.backup.data.base.LEGACY_CONDITION_BACKUP_MATCH_REGEX
import com.buzbuz.smartautoclicker.core.common.backup.data.base.SMART_SCENARIO_BACKUP_MATCH_REGEX
import com.buzbuz.smartautoclicker.core.common.backup.data.base.ScenarioBackupDataSource
import com.buzbuz.smartautoclicker.core.common.backup.data.base.ScenarioBackupSerializer
import com.buzbuz.smartautoclicker.core.common.backup.data.base.backupFolderName
import com.buzbuz.smartautoclicker.core.common.backup.data.base.scenarioBackupFileName
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.domain.SmartScenarioBackupCodec
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition

import java.io.File

internal class SmartBackupDataSource(
    private val appDataDir: File,
    private val codec: SmartScenarioBackupCodec,
): ScenarioBackupDataSource<SmartScenarioBackup, SmartBackupScenario>(appDataDir) {

    /** Regex matching a scenario json file into its folder in a backup archive. */
    private val scenarioUnzipMatchRegex = SMART_SCENARIO_BACKUP_MATCH_REGEX.toRegex()
    /** Regex matching a condition file (png) into its folder in a backup archive. */
    private val conditionUnzipMatchRegex = CONDITION_BACKUP_MATCH_REGEX.toRegex()
    /** Regex matching a legacy condition file (raw pixels) into its folder in a backup archive. */
    private val legacyConditionUnzipMatchRegex = LEGACY_CONDITION_BACKUP_MATCH_REGEX.toRegex()

    var screenCompatWarning = false
        private set

    override val serializer: ScenarioBackupSerializer<SmartScenarioBackup> = ScenarioSerializer(codec)

    override fun isScenarioBackupFileZipEntry(fileName: String): Boolean =
        fileName.matches(scenarioUnzipMatchRegex)

    override fun isScenarioBackupAdditionalFileZipEntry(fileName: String): Boolean =
        fileName.matches(conditionUnzipMatchRegex) || fileName.matches(legacyConditionUnzipMatchRegex)

    override fun getBackupAdditionalFilesPaths(scenario: SmartBackupScenario): Set<String> =
        scenario.imageConditionPaths

    override fun getBackupZipFolderName(scenario: SmartBackupScenario): String =
        scenario.backupFolderName()

    override fun getBackupFileName(scenario: SmartBackupScenario): String =
        scenario.scenarioBackupFileName()

    override fun createBackupFromScenario(scenario: SmartBackupScenario, screenSize: Point): SmartScenarioBackup =
        SmartScenarioBackup(
            scenario = scenario,
            screenWidth = screenSize.x,
            screenHeight = screenSize.y,
            version = codec.version,
        )

    override fun verifyExtractedBackup(backup: SmartScenarioBackup, screenSize: Point): SmartBackupScenario? {
        Log.i(TAG, "Verifying smart scenario ${backup.scenario.scenarioId}")

        backup.scenario.content.events.forEach { event ->
            if (event.actions.isEmpty()) {
                Log.w(TAG, "Invalid scenario, action list is empty.")
                return null
            }

            if (event.conditions.isEmpty()) {
                Log.w(TAG, "Invalid scenario, condition list is empty.")
                return null
            }

            event.conditions.forEach { condition ->
                if (condition is ScreenCondition.Image && !File(appDataDir, condition.path).exists()) {
                    Log.w(TAG, "Invalid screen condition, ${condition.path} file does not exist.")
                    return null
                }
            }
        }

        if (!screenCompatWarning) {
            screenCompatWarning = hasDifferentScreenSize(
                currentWidth = screenSize.x,
                currentHeight = screenSize.y,
                backupWidth = backup.screenWidth,
                backupHeight = backup.screenHeight,
            )
        }

        Log.i(TAG, "Smart scenario is valid, has warnings: $screenCompatWarning")
        return backup.scenario
    }

    override fun reset() {
        super.reset()
        screenCompatWarning = false
    }
}

/** Tag for logs. */
private const val TAG = "SmartBackupEngine"

internal fun hasDifferentScreenSize(
    currentWidth: Int,
    currentHeight: Int,
    backupWidth: Int,
    backupHeight: Int,
): Boolean {
    val sameOrientation = currentWidth == backupWidth && currentHeight == backupHeight
    val rotatedOrientation = currentWidth == backupHeight && currentHeight == backupWidth

    return !sameOrientation && !rotatedOrientation
}
