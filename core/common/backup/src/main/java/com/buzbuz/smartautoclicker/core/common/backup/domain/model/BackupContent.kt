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

import com.buzbuz.smartautoclicker.core.common.backup.data.model.DecodedScenario

/**
 * The content of a backup file, as read by the first pass of an import.
 * It keeps the decoded scenarios, so the import only has to extract the images and insert them.
 *
 * @param file the backup file.
 * @param items the scenarios found in the backup, in the backup order.
 */
class BackupContent internal constructor(
    val file: BackupFileInfo,
    val items: List<BackupItem>,
    internal val decodedScenarios: Map<ScenarioKey, DecodedScenario>,
) {
    override fun toString(): String = "BackupContent(file=$file, items=$items)"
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

enum class BackupItemStatus {
    IMPORTABLE,
    /** Created by a newer version of the application. */
    NEWER_VERSION,
    /** The json can't be decoded, the scenario is invalid, or a condition image is missing from the backup. */
    DAMAGED,
}

sealed interface BackupItemSummary {
    data class Smart(val eventCount: Int, val groupCount: Int) : BackupItemSummary
    data class Dumb(val actionCount: Int, val repeatCount: Int, val isRepeatInfinite: Boolean) : BackupItemSummary
}

/** Result of the first pass of an import. */
sealed interface BackupReadResult {
    data class Success(val content: BackupContent) : BackupReadResult
    data class Error(val cause: BackupError) : BackupReadResult
}
