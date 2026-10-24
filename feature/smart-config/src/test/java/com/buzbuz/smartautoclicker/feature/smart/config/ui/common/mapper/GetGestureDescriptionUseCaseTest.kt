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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.mapper

import android.content.Context
import android.graphics.Point
import android.graphics.PointF
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureDescription
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.action.GetGestureDescriptionUseCase

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetGestureDescriptionUseCaseTest {

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk()
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()
    private val mockBitmapRepository: BitmapRepository = mockk()

    private lateinit var context: Context
    private lateinit var useCase: GetGestureDescriptionUseCase

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.getEditedEventScreenConditions() } returns listOf(
            colorCondition(FIRST_CONDITION_ID, Rect(0, 0, 10, 10)),
            colorCondition(SECOND_CONDITION_ID, Rect(100, 200, 300, 400)),
        )
        every { mockEditionState.getEditedEvent() } returns null
        every { mockEditionState.getAllEditedCounters() } returns emptyList()
        every { mockDisplayConfigManager.displayConfig } returns mockk { every { sizePx } returns Point(1080, 1920) }

        useCase = GetGestureDescriptionUseCase(
            context = context,
            editionRepository = mockEditionRepository,
            displayConfigManager = mockDisplayConfigManager,
            bitmapRepository = mockBitmapRepository,
        )
    }

    @Test
    fun `literal positions are displayed as is`() = runTest {
        val description = useCase(gesture(pressPosition = coordinates(100, 200)))

        assertEquals(250L, description.totalDurationMs)
        assertEquals(listOf(PointF(100f, 200f), PointF(300f, 400f)), description.waypointPositions())
    }

    @Test
    fun `condition position is at the center of its condition, with its display`() = runTest {
        val description = useCase(gesture(pressPosition = Position.Condition(SECOND_CONDITION_ID)))

        val press = description.fingers.single().waypoints.first()
        assertEquals(PointF(200f, 300f), press.position)
        assertNotNull(press.condition)
    }

    @Test
    fun `condition position uses the first condition with the OR operator`() = runTest {
        every { mockEditionState.getEditedEvent() } returns screenEvent(conditionOperator = OR)

        val description = useCase(gesture(pressPosition = Position.Condition(SECOND_CONDITION_ID)))

        assertEquals(PointF(5f, 5f), description.waypointPositions().first())
    }

    @Test
    fun `counter coordinates are at the start value of their counter`() = runTest {
        every { mockEditionState.getAllEditedCounters() } returns listOf(
            Counter(counterName = "x", defaultValue = 42.0, scenarioId = SCENARIO_ID),
        )

        val description = useCase(
            gesture(pressPosition = Position.Coordinates(CoordinatesValue.Counter("x"), CoordinatesValue.Literal(7)))
        )

        assertEquals(PointF(42f, 7f), description.waypointPositions().first())
    }

    @Test
    fun `only the single editable motion is editable`() = runTest {
        val description = useCase(gesture(), singleEditableMotionId = Identifier(id = MOVE_ID))

        assertEquals(listOf(false, true), description.fingers.single().waypoints.map { it.isEditable })
    }

    private fun GestureDescription.waypointPositions() =
        fingers.single().waypoints.map { it.position }

    private fun gesture(pressPosition: Position = coordinates(100, 200)) = Gesture(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = "Swipe",
        priority = 0,
        fingers = listOf(
            GestureFinger(
                id = Identifier(id = 1L),
                startTimeMs = 0L,
                motions = listOf(
                    GestureFingerMotion.Press(Identifier(id = PRESS_ID), pressPosition, coordinates(0, 0)),
                    GestureFingerMotion.Move(Identifier(id = MOVE_ID), coordinates(300, 400), coordinates(0, 0), 250L),
                    GestureFingerMotion.Release(Identifier(id = RELEASE_ID)),
                ),
            ),
        ),
    )

    private fun coordinates(x: Int, y: Int) =
        Position.Coordinates(x = CoordinatesValue.Literal(x), y = CoordinatesValue.Literal(y))

    private fun colorCondition(id: Identifier, area: Rect) = ScreenCondition.Color(
        id = id,
        eventId = EVENT_ID,
        name = "Pixel",
        threshold = 1,
        shouldBeDetected = true,
        priority = 0,
        color = 0xFFFF0000.toInt(),
        detectionArea = area,
    )

    private fun screenEvent(conditionOperator: Int) = ScreenEvent(
        id = EVENT_ID,
        scenarioId = SCENARIO_ID,
        name = "Event",
        conditionOperator = conditionOperator,
        priority = 0,
        keepDetecting = false,
        cooldownMs = 0,
    )
}

private val SCENARIO_ID = Identifier(id = 5L)
private val EVENT_ID = Identifier(id = 10L)
private val FIRST_CONDITION_ID = Identifier(id = 20L)
private val SECOND_CONDITION_ID = Identifier(id = 21L)
private const val PRESS_ID = 100L
private const val MOVE_ID = 101L
private const val RELEASE_ID = 102L
