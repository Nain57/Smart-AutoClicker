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

import com.buzbuz.smartautoclicker.core.domain.IRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.feature.overlay.debugging.utils.findWithId

import javax.inject.Inject

/** The event of a debug report occurrence, read in the screen or trigger events of its scenario. */
class GetOccurrenceEventUseCase @Inject constructor(
    private val smartRepository: IRepository,
) {

    /** @return the event of the occurrence, or null if it doesn't exist anymore. */
    suspend operator fun invoke(scenarioId: Long, occurrence: DebugReportEventOccurrence): Event? =
        when (occurrence) {
            is DebugReportEventOccurrence.ScreenEvent,
            is DebugReportEventOccurrence.HeldEventCheck.Screen -> smartRepository.getScreenEvents(scenarioId)
            is DebugReportEventOccurrence.TriggerEvent,
            is DebugReportEventOccurrence.HeldEventCheck.Trigger -> smartRepository.getTriggerEvents(scenarioId)
        }.findWithId(occurrence.eventId)
}
