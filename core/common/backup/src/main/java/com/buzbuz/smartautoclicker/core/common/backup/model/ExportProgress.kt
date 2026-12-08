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

/** The steps of an export, in their execution order. */
enum class ExportStep {
    /** The scenario jsons are being written. */
    WRITING_SCENARIOS,
    /** The condition images of the smart scenarios are being written. */
    PACKING_IMAGES,
}

/** Progress of an export. */
sealed interface ExportProgress {

    /**
     * The export is running.
     *
     * @param step the current step.
     * @param done the number of items of the current step written.
     * @param total the number of items of the current step.
     * @param overallDone the number of scenarios and images written.
     * @param overallTotal the number of scenarios and images to write.
     */
    data class Running(
        val step: ExportStep,
        val done: Int,
        val total: Int,
        val overallDone: Int,
        val overallTotal: Int,
    ) : ExportProgress

    /**
     * The export is over.
     * @param file the backup file written.
     * @param scenarioCount the number of scenarios exported.
     */
    data class Done(val file: BackupFileInfo, val scenarioCount: Int) : ExportProgress

    /**
     * The export has failed. The partial file has been deleted (best effort).
     * @param cause the cause of the error.
     */
    data class Error(val cause: BackupError) : ExportProgress
}
