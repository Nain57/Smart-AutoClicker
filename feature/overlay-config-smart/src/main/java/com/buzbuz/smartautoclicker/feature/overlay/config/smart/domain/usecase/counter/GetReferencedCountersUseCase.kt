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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.ReferencedCounter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** The counters of the edited scenario, sorted by name, with their read and write references. */
class GetReferencedCountersUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
    private val getCounterReadReferencesUseCase: GetCounterReadReferencesUseCase,
    private val getCounterWriteReferencesUseCase: GetCounterWriteReferencesUseCase,
) {

    operator fun invoke(): Flow<List<ReferencedCounter>> =
        combine(
            editionRepository.editionState.allEditedCountersFlow,
            getCounterReadReferencesUseCase(),
            getCounterWriteReferencesUseCase(),
        ) { counters, readRefs, writeRefs ->
            counters
                .map { counter ->
                    ReferencedCounter(
                        counter = counter,
                        readReferences = readRefs[counter.counterName] ?: emptySet(),
                        writeReferences = writeRefs[counter.counterName] ?: emptySet(),
                    )
                }
                .sortedBy { it.counter.counterName }
        }
}
