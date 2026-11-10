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
package com.buzbuz.smartautoclicker.core.smart.debugging.engine.recorder

import com.buzbuz.smartautoclicker.core.processing.domain.model.ProcessedConditionResult
import javax.inject.Inject


internal class ScreenConditionOccurrenceRecorder @Inject constructor() {

    private val conditionDurationRecorder: DurationRecorder = DurationRecorder()

    private val detectionDurationsMs: MutableMap<Long, Long> = mutableMapOf()


    fun onEventProcessingStarted() {
        reset()
    }

    fun onImageConditionProcessingStarted() {
        conditionDurationRecorder.start()
    }

    fun onImageConditionProcessingCompleted(result: ProcessedConditionResult.Screen) {
        detectionDurationsMs[result.condition.id.databaseId] = conditionDurationRecorder.durationMs()
        conditionDurationRecorder.reset()
    }

    /** @return the detection duration of the screen condition for the current event, or 0 if it wasn't recorded. */
    fun getDetectionDurationMs(conditionId: Long): Long =
        detectionDurationsMs[conditionId] ?: 0L

    fun reset() {
        conditionDurationRecorder.reset()
        detectionDurationsMs.clear()
    }
}
