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
 * The content of a backup file, as read by the first pass of an import.
 * It can only be created by [com.buzbuz.smartautoclicker.core.common.backup.BackupRepository.readBackup], as it also
 * keeps the decoded scenarios for the import.
 */
interface BackupContent {
    /** The backup file. */
    val file: BackupFileInfo
    /** The scenarios found in the backup, in the backup order. */
    val items: List<BackupItem>
}

/**
 * A scenario found in a backup.
 *
 * @param key the type and identifier of the scenario in the backup.
 * @param name the name of the scenario, null if it can't be read.
 * @param summary the summary of the scenario content, null if it isn't importable.
 * @param status tells if the scenario can be imported.
 * @param screenSizeMismatch true if the scenario has been created on a device with a different screen size. Always
 *   false if the scenario isn't importable, or if the backup doesn't contain the screen size.
 * @param imageCount the number of condition images of the scenario. Always 0 if the scenario isn't importable.
 */
data class BackupItem(
    val key: ScenarioKey,
    val name: String?,
    val summary: BackupItemSummary?,
    val status: BackupItemStatus,
    val screenSizeMismatch: Boolean,
    val imageCount: Int,
)

/** Tells if a scenario found in a backup can be imported. */
enum class BackupItemStatus {
    /** The scenario is valid, and all of its condition images are in the backup. */
    IMPORTABLE,
    /** Created by a newer version of the application. */
    NEWER_VERSION,
    /** The json can't be decoded, the scenario is invalid, or a condition image is missing from the backup. */
    DAMAGED,
}

/** Summary of the content of an importable scenario, depending on its type. */
sealed interface BackupItemSummary {

    /**
     * Summary of a smart scenario.
     *
     * @param eventCount the number of events of the scenario.
     * @param groupCount the number of event groups of the scenario.
     */
    data class Smart(val eventCount: Int, val groupCount: Int) : BackupItemSummary

    /**
     * Summary of a dumb scenario.
     *
     * @param actionCount the number of actions of the scenario.
     * @param repeatCount the number of times the scenario is repeated. Ignored if [isRepeatInfinite] is true.
     * @param isRepeatInfinite true if the scenario is repeated until stopped.
     */
    data class Dumb(val actionCount: Int, val repeatCount: Int, val isRepeatInfinite: Boolean) : BackupItemSummary
}

/** Result of the first pass of an import. */
sealed interface BackupReadResult {

    /**
     * The backup has been read. Damaged scenarios or scenarios from a newer version don't fail the read, they are
     * reported in the [BackupContent.items].
     *
     * @param content the content of the backup.
     */
    data class Success(val content: BackupContent) : BackupReadResult

    /**
     * The backup can't be read.
     *
     * @param cause the cause of the error.
     */
    data class Error(val cause: BackupError) : BackupReadResult
}
