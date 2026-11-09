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
package com.buzbuz.smartautoclicker.feature.launcher.ui.backup

/** State of the [BackupDialog]. */
data class BackupUiState(
    val isImport: Boolean,
    val step: BackupStep,
) {
    /** True while nothing has been written, the dialog can be cancelled. */
    val canBeCancelled: Boolean
        get() = step == BackupStep.FileSelection || step == BackupStep.Error

    /** True once the backup is over, the user can close the dialog. */
    val canBeClosed: Boolean
        get() = step is BackupStep.Completed
}

sealed interface BackupStep {

    /** Waiting for the user to select the backup file. */
    data object FileSelection : BackupStep

    /**
     * @param progress the number of scenarios processed.
     * @param maxProgress the total number of scenarios to process. Only known for exports.
     */
    data class Loading(val progress: Int, val maxProgress: Int) : BackupStep

    /** The imported data is being verified. */
    data object Verification : BackupStep

    data object Error : BackupStep

    /** @param compatWarning true if a scenario was created on a device with a different screen size. */
    data class Completed(val successCount: Int, val failureCount: Int, val compatWarning: Boolean) : BackupStep
}
