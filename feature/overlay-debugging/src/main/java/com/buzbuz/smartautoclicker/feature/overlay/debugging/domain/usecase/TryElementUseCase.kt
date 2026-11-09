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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase

import android.content.Context

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.core.processing.domain.model.DetectionState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugLiveDetectionResultUseCase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Tries a single element of a scenario on the current screen, and provides its live detection results. */
class TryElementUseCase @Inject constructor(
    private val smartProcessingRepository: SmartProcessingRepository,
    private val getDebugLiveDetectionResult: GetDebugLiveDetectionResultUseCase,
) {

    private val isTrying: Flow<Boolean> = smartProcessingRepository.detectionState
        .map { state -> state == DetectionState.DETECTING }
        .distinctUntilChanged()

    /**
     * @param minDisplayDuration the minimum duration each result is kept before being reset to null.
     * @return the last processing results of the tried element, fulfilled or not. Null while nothing is tried.
     */
    fun results(minDisplayDuration: Duration = DEFAULT_RESULT_DISPLAY_DURATION): Flow<DebugLiveEventOccurrence?> =
        getDebugLiveDetectionResult(minDisplayDuration = minDisplayDuration, filterNotFulfilled = false)
            .combine(isTrying) { result, trying -> if (trying) result else null }

    suspend fun tryEvent(context: Context, scenario: Scenario, event: ScreenEvent) {
        delay(TRY_START_DELAY)
        smartProcessingRepository.tryEvent(context, scenario, event)
    }

    suspend fun tryScreenCondition(context: Context, scenario: Scenario, condition: ScreenCondition) {
        delay(TRY_START_DELAY)
        smartProcessingRepository.tryScreenCondition(context, scenario, condition)
    }

    /** Stop the current try, if any. */
    fun stop() {
        if (smartProcessingRepository.isRunning()) smartProcessingRepository.stopDetection()
    }
}

/** Lets the overlay windows hide before the first screen capture, they would be detected otherwise. */
private val TRY_START_DELAY = 500.milliseconds
private val DEFAULT_RESULT_DISPLAY_DURATION = 3.seconds
