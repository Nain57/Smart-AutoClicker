/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.processing.utils

import android.graphics.Rect

import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.DetectionType
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow

/** Test data and helpers for the detection tests. */
internal object ProcessingData {

    /**
     * Instantiates a new event with only the useful values for the tests.
     * @param operator the operator between each condition, set on their links.
     */
    fun newEvent(
        id: Long = 1L,
        @ConditionOperator operator: Int = AND,
        actions: List<Action> = emptyList(),
        conditions: List< ScreenCondition.Image> = emptyList(),
        enableOnStart: Boolean = true,
    ) = Event(
        id = Identifier(databaseId = id),
        groupId = Identifier(databaseId = 1L),
        name = "TOTO",
        priority = 0,
        actions = actions.toMutableList(),
        conditions = conditions.map { condition -> condition.copy(link = ConditionLink(operator = operator)) },
        enabledOnStart = enableOnStart,
        executionFlow = EventExecutionFlow.BREAK_FRAME,
        cooldownMs = 0,
    )

    /** Instantiates a new condition with only the useful values for the tests. */
    fun newCondition(
        path: String,
        area: Rect,
        threshold: Int,
        @DetectionType detectionType: Int,
        shouldBeDetected: Boolean = true,
    ) =  ScreenCondition.Image(
        Identifier(databaseId = 1L),
        Identifier(databaseId = 1L),
        "TOTO",
        threshold,
        shouldBeDetected,
        0,
        path,
        area,
        detectionType,
        null
    )

    /** Instantiates a new broadcast received condition with only the useful values for the tests. */
    fun newBroadcastCondition(
        id: Long,
        action: String,
        source: BroadcastSource = BroadcastSource.RAW,
        clearWhenVerified: Boolean = true,
        @ConditionOperator operator: Int = AND,
        appMessage: String? = if (source.app != null) "event" else null,
    ) = TriggerCondition.OnBroadcastReceived(
        id = Identifier(databaseId = id),
        eventId = Identifier(databaseId = 1L),
        name = "Broadcast $id",
        priority = 0,
        source = source,
        intentAction = action,
        appMessage = appMessage,
        clearWhenVerified = clearWhenVerified,
        link = ConditionLink(operator = operator),
    )
}