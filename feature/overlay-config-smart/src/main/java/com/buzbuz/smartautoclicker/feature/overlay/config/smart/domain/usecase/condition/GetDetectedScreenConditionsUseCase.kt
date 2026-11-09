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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import javax.inject.Inject

/**
 * The screen conditions of the edited event that must be detected. Only those have a position on the screen once the
 * event is fulfilled, and can be used as a target by the actions.
 */
class GetDetectedScreenConditionsUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
) {

    /** @return the detected conditions of the edited event, empty if there is none or if it isn't a screen event. */
    operator fun invoke(): Flow<List<ScreenCondition>> =
        editionRepository.editionState.editedEventScreenConditionsState
            .map { state -> state.value?.filter { it.shouldBeDetected } ?: emptyList() }
}
