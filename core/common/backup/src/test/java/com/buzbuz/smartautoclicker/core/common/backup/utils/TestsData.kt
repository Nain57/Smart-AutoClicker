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
package com.buzbuz.smartautoclicker.core.common.backup.utils

import com.buzbuz.smartautoclicker.core.database.entity.ActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventType
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbActionEntity
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbActionType
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbActionWithFingers
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioEntity
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioWithActions

/* ------- Dumb scenarios ------- */

internal fun dumbScenario(
    id: Long = 1L,
    actions: List<DumbActionWithFingers> = listOf(dumbClick(scenarioId = id)),
): DumbScenarioWithActions =
    DumbScenarioWithActions(
        scenario = DumbScenarioEntity(
            id = id,
            name = "Dumb scenario $id",
            repeatCount = 3,
            isRepeatInfinite = false,
            maxDurationMin = 10,
            isDurationInfinite = true,
            randomize = false,
        ),
        dumbActions = actions,
        stats = null,
    )

internal fun dumbClick(id: Long = 1L, scenarioId: Long = 1L): DumbActionWithFingers =
    DumbActionWithFingers(
        action = DumbActionEntity(
            id = id,
            dumbScenarioId = scenarioId,
            name = "Click $id",
            type = DumbActionType.CLICK,
            repeatCount = 1,
            isRepeatInfinite = false,
            repeatDelay = 0,
            pressDuration = 1,
            x = 10,
            y = 20,
        ),
        gestureFingers = emptyList(),
    )

/* ------- Smart scenarios ------- */

internal fun smartScenario(
    id: Long = 1L,
    events: List<CompleteEventEntity> = listOf(imageEvent(scenarioId = id)),
): CompleteScenario =
    CompleteScenario(
        scenario = ScenarioEntity(id = id, name = "Smart scenario $id", detectionQuality = 600),
        events = events,
        counters = emptyList(),
    )

internal fun imageEvent(
    id: Long = 1L,
    scenarioId: Long = 1L,
    conditions: List<ConditionEntity> = listOf(imageCondition(eventId = id)),
    actions: List<CompleteActionEntity> = listOf(pauseAction(eventId = id)),
): CompleteEventEntity =
    event(id, scenarioId, EventType.IMAGE_EVENT, conditions, actions)

internal fun triggerEvent(
    id: Long = 1L,
    scenarioId: Long = 1L,
    conditions: List<ConditionEntity> = listOf(timerCondition(eventId = id)),
    actions: List<CompleteActionEntity> = listOf(pauseAction(eventId = id)),
): CompleteEventEntity =
    event(id, scenarioId, EventType.TRIGGER_EVENT, conditions, actions)

private fun event(
    id: Long,
    scenarioId: Long,
    type: EventType,
    conditions: List<ConditionEntity>,
    actions: List<CompleteActionEntity>,
): CompleteEventEntity =
    CompleteEventEntity(
        event = EventEntity(
            id = id,
            scenarioId = scenarioId,
            name = "Event $id",
            conditionOperator = 1,
            priority = 0,
            type = type,
        ),
        actions = actions,
        conditions = conditions,
    )

internal fun imageCondition(id: Long = 1L, eventId: Long = 1L, path: String? = conditionFileName(id)): ConditionEntity =
    ConditionEntity(
        id = id,
        eventId = eventId,
        name = "Image condition $id",
        type = ConditionType.ON_IMAGE_DETECTED,
        priority = 0,
        shouldBeDetected = true,
        path = path,
        areaLeft = 1,
        areaTop = 2,
        areaRight = 3,
        areaBottom = 4,
        threshold = 5,
        detectionType = 1,
    )

internal fun textCondition(id: Long = 1L, eventId: Long = 1L): ConditionEntity =
    ConditionEntity(
        id = id,
        eventId = eventId,
        name = "Text condition $id",
        type = ConditionType.ON_TEXT_DETECTED,
        priority = 0,
        shouldBeDetected = true,
        threshold = 5,
        detectionType = 1,
        textToDetect = "Hello",
    )

internal fun timerCondition(id: Long = 1L, eventId: Long = 1L): ConditionEntity =
    ConditionEntity(
        id = id,
        eventId = eventId,
        name = "Timer condition $id",
        type = ConditionType.ON_TIMER_REACHED,
        priority = 0,
        timerValueMs = 1_000,
        restartWhenReached = false,
    )

internal fun pauseAction(id: Long = 1L, eventId: Long = 1L): CompleteActionEntity =
    CompleteActionEntity(
        action = ActionEntity(
            id = id,
            eventId = eventId,
            name = "Pause $id",
            type = ActionType.PAUSE,
            pauseDuration = 50,
            isBroadcast = false,
            componentName = "",
        ),
        gestureFingers = emptyList(),
        intentExtras = emptyList(),
        eventsToggle = emptyList(),
    )

internal fun conditionFileName(conditionId: Long): String =
    "Condition_$conditionId.png"
