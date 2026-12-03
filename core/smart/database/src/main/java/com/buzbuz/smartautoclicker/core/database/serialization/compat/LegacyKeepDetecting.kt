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
package com.buzbuz.smartautoclicker.core.database.serialization.compat

import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.EventExecutionFlowType

/**
 * Converts a scenario serialized before the event execution flow, the same way the database migration from v28 to v29
 * does it.
 *
 * @param keepDetectingEvents the identifiers of the events with `keepDetecting` set to true.
 */
internal fun CompleteScenario.withLegacyKeepDetecting(keepDetectingEvents: Set<Long>): CompleteScenario =
    copy(
        eventGroups = eventGroups.map { completeGroup ->
            completeGroup.copy(
                events = completeGroup.events.map { completeEvent ->
                    completeEvent.copy(
                        event = completeEvent.event.copy(
                            executionFlow = getLegacyExecutionFlow(completeEvent.event.id in keepDetectingEvents),
                        ),
                    )
                },
            )
        },
    )

internal fun getLegacyExecutionFlow(keepDetecting: Boolean?): EventExecutionFlowType =
    if (keepDetecting == true) EventExecutionFlowType.CONTINUE
    else EventExecutionFlowType.BREAK_FRAME
