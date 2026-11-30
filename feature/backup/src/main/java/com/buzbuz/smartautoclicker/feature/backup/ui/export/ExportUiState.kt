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
package com.buzbuz.smartautoclicker.feature.backup.ui.export

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ExportStep
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortSettings
import com.buzbuz.smartautoclicker.feature.backup.domain.ExportableScenario

/** Ui state of the [ExportScreen]: the selection of the scenarios, then the export itself. */
sealed interface ExportUiState {

    /**
     * The user is selecting the scenarios to export.
     *
     * @param sortSettings the filters and sort of the list, null when the user has disabled them.
     * @param items the scenarios matching the filters.
     * @param hasExportableScenarios false when no scenario can be exported, whatever the filters.
     * @param selectedCount the number of selected scenarios in [items]. Those hidden by the filters are not exported.
     * @param sizeEstimateBytes the estimated size of the backup, null if unknown yet or nothing is selected.
     */
    data class Selecting(
        val sortSettings: ScenarioSortSettings?,
        val items: List<ExportItem>,
        val hasExportableScenarios: Boolean,
        val selectedCount: Int,
        val sizeEstimateBytes: Long?,
    ) : ExportUiState {
        val isAllSelected: Boolean = items.isNotEmpty() && selectedCount == items.size
        val canExport: Boolean = selectedCount > 0
    }

    /** The scenarios exported, and the estimated size of the backup (null if unknown). */
    sealed interface Working : ExportUiState {
        val scenarioCount: Int
        val sizeBytes: Long?
    }

    /**
     * The export is running, the user can't leave the screen.
     *
     * @param done the number of items of the current [step] written.
     * @param total the number of items of the current [step].
     * @param progress the overall progress, between 0 and 1.
     */
    data class Exporting(
        override val scenarioCount: Int,
        override val sizeBytes: Long?,
        val step: ExportStep,
        val done: Int,
        val total: Int,
        val progress: Float,
    ) : Working

    /**
     * The backup is written into [file].
     *
     * @param sizeBytes the size of the file, or the estimated one if it can't be read.
     * @param imageCount the number of condition images in the backup.
     */
    data class Exported(
        override val scenarioCount: Int,
        override val sizeBytes: Long?,
        val imageCount: Int,
        val file: BackupFileInfo,
    ) : Working

    /** The export has failed, the partial file has been deleted. */
    data class Failed(
        override val scenarioCount: Int,
        override val sizeBytes: Long?,
        val cause: BackupError,
    ) : Working
}

/** A scenario of the selection list. */
data class ExportItem(
    val scenario: ExportableScenario,
    val isSelected: Boolean,
) {
    val key: String = scenario.key.toString()
}
