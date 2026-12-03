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
package com.buzbuz.smartautoclicker.core.processing.tests.processor.gesture

import android.graphics.Point
import android.graphics.Rect

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.processing.data.processor.ConditionsResults
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.ProcessingState
import com.buzbuz.smartautoclicker.core.processing.domain.model.ProcessedConditionResult
import com.buzbuz.smartautoclicker.core.processing.utils.TestThirdPartyRepository

/** Builds the domain objects consumed by the gesture resolver. */
internal object FingerResolverTestData {

    const val COUNTER_NAME = "counter"
    const val COUNTER_VALUE = 300

    private val SCENARIO_ID = Identifier(databaseId = 1L)
    private val EVENT_ID = Identifier(databaseId = 2L)
    private val ITEM_ID = Identifier(databaseId = 3L)

    fun newProcessingState(): ProcessingState = ProcessingState(
        eventGroups = emptyList(),
        counters = listOf(Counter(COUNTER_NAME, COUNTER_VALUE.toDouble(), SCENARIO_ID)),
        thirdPartyRepository = TestThirdPartyRepository,
        progressListener = null,
    )

    fun newScreenEvent(conditions: List<ScreenCondition> = emptyList()): Event = Event(
        id = EVENT_ID,
        groupId = SCENARIO_ID,
        name = "Event",
        conditions = conditions,
        actions = emptyList(),
        enabledOnStart = true,
        priority = 0,
        executionFlow = EventExecutionFlow.BREAK_FRAME,
        cooldownMs = 0L,
    )

    fun newTriggerEvent(): Event =
        newScreenEvent(conditions = emptyList())

    fun newCondition(id: Long, shouldBeDetected: Boolean = true): ScreenCondition.Image = ScreenCondition.Image(
        id = Identifier(databaseId = id),
        eventId = EVENT_ID,
        name = "Condition",
        threshold = 10,
        shouldBeDetected = shouldBeDetected,
        priority = 0,
        path = "path",
        area = Rect(),
        detectionType = EXACT,
    )

    /** A null position is a condition evaluated but not detected. */
    fun newConditionsResults(vararg results: Pair<ScreenCondition, Point?>): ConditionsResults =
        ConditionsResults().apply {
            results.forEach { (condition, position) ->
                addResult(
                    conditionId = condition.id,
                    result = ProcessedConditionResult.Screen(
                        isFulfilled = (position != null) == condition.shouldBeDetected,
                        haveBeenDetected = position != null,
                        condition = condition,
                        confidenceRate = 100.0,
                        position = position,
                        size = position?.let { Point(10, 10) },
                    ),
                )
            }
        }

    fun newGesture(vararg fingers: GestureFinger): Gesture =
        Gesture(id = ITEM_ID, eventId = EVENT_ID, name = "Gesture", priority = 0, fingers = fingers.toList())

    fun newFinger(startTimeMs: Long = 0L, vararg motions: GestureFingerMotion): GestureFinger =
        GestureFinger(id = ITEM_ID, startTimeMs = startTimeMs, motions = motions.toList())

    fun newTapFinger(x: Int, y: Int, startTimeMs: Long = 0L): GestureFinger =
        newFinger(startTimeMs, press(x, y), release())

    fun coordinates(x: Int, y: Int): Position.Coordinates =
        Position.Coordinates(CoordinatesValue.Literal(x), CoordinatesValue.Literal(y))

    fun press(x: Int, y: Int): GestureFingerMotion.Press =
        press(coordinates(x, y))

    fun press(position: Position, offset: Position = coordinates(0, 0)): GestureFingerMotion.Press =
        GestureFingerMotion.Press(ITEM_ID, position, offset)

    fun move(x: Int, y: Int, durationMs: Long): GestureFingerMotion.Move =
        move(coordinates(x, y), durationMs = durationMs)

    fun move(
        position: Position,
        offset: Position = coordinates(0, 0),
        durationMs: Long,
    ): GestureFingerMotion.Move =
        GestureFingerMotion.Move(ITEM_ID, position, offset, durationMs)

    fun wait(durationMs: Long): GestureFingerMotion.Wait =
        GestureFingerMotion.Wait(ITEM_ID, durationMs)

    fun release(): GestureFingerMotion.Release =
        GestureFingerMotion.Release(ITEM_ID)
}

