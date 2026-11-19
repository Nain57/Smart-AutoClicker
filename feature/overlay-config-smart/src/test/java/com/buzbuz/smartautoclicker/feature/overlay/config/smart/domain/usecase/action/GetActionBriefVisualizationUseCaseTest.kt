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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import android.content.Context
import android.graphics.Point
import android.graphics.PointF
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionBriefVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetActionBriefVisualizationUseCaseTest {

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk()
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()
    private val mockBitmapRepository: BitmapRepository = mockk()

    private lateinit var context: Context
    private lateinit var useCase: GetActionBriefVisualizationUseCase

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.getEditedEventScreenConditions() } returns listOf(colorCondition())
        every { mockEditionState.getEditedEvent() } returns null
        every { mockEditionState.getAllEditedCounters() } returns emptyList()
        every { mockDisplayConfigManager.displayConfig } returns mockk { every { sizePx } returns Point(1080, 1920) }

        useCase = GetActionBriefVisualizationUseCase(
            editionRepository = mockEditionRepository,
            getScreenConditionUiItem = GetScreenConditionUiItemUseCase(context),
            getGestureDescription = GetGestureDescriptionUseCase(
                context = context,
                editionRepository = mockEditionRepository,
                displayConfigManager = mockDisplayConfigManager,
                bitmapRepository = mockBitmapRepository,
            ),
        )
    }

    @Test
    fun `click on coordinates is visualized at its position`() = runTest {
        assertEquals(
            ActionBriefVisualization.Click(position = PointF(150f, 300f), pressDurationMs = 50L),
            useCase(click(position = coordinates(150, 300), pressDurationMs = 50L)),
        )
    }

    @Test
    fun `click on a condition is visualized with the condition`() = runTest {
        assertEquals(
            ActionBriefVisualization.Click(
                position = null,
                pressDurationMs = 50L,
                condition = ScreenConditionVisualization.Color(CONDITION_COLOR),
            ),
            useCase(click(position = Position.Condition(ConditionTarget.Specific(CONDITION_ID)), pressDurationMs = 50L)),
        )
    }

    @Test
    fun `click on an unknown condition is visualized without condition`() = runTest {
        assertEquals(
            ActionBriefVisualization.Click(position = null, pressDurationMs = 50L),
            useCase(click(position = Position.Condition(ConditionTarget.Specific(Identifier(id = 99L))), pressDurationMs = 50L)),
        )
    }

    @Test
    fun `click on a counter position has no position`() = runTest {
        val position = Position.Coordinates(x = CoordinatesValue.Counter("x"), y = CoordinatesValue.Literal(10))

        assertEquals(
            ActionBriefVisualization.Click(position = null, pressDurationMs = 1L),
            useCase(click(position = position, pressDurationMs = null)),
        )
    }

    @Test
    fun `pause is visualized with its duration`() = runTest {
        assertEquals(ActionBriefVisualization.Pause(durationMs = 800L), useCase(pause(durationMs = 800L)))
        assertEquals(ActionBriefVisualization.Pause(durationMs = 1L), useCase(pause(durationMs = null)))
    }

    @Test
    fun `action without screen effect is visualized with its icon`() = runTest {
        val action = SystemAction(
            id = ACTION_ID,
            eventId = EVENT_ID,
            name = "Back",
            priority = 0,
            type = SystemAction.Type.BACK,
        )

        assertEquals(ActionBriefVisualization.Icon(R.drawable.ic_action_system), useCase(action))
    }

    @Test
    fun `gesture is visualized with its finger path`() = runTest {
        val gesture = Gesture(
            id = ACTION_ID,
            eventId = EVENT_ID,
            name = "Swipe",
            priority = 0,
            fingers = listOf(
                GestureFinger(
                    id = Identifier(id = 1L),
                    startTimeMs = 0L,
                    motions = listOf(
                        GestureFingerMotion.Press(Identifier(id = 1L), coordinates(100, 200), coordinates(0, 0)),
                        GestureFingerMotion.Move(Identifier(id = 2L), coordinates(300, 400), coordinates(0, 0), 250L),
                        GestureFingerMotion.Release(Identifier(id = 3L)),
                    ),
                ),
            ),
        )

        val description = (useCase(gesture) as ActionBriefVisualization.Gesture).description

        assertEquals(250L, description.totalDurationMs)
        assertEquals(
            listOf(PointF(100f, 200f), PointF(300f, 400f)),
            description.fingers.single().waypoints.map { it.position },
        )
    }

    private fun click(position: Position, pressDurationMs: Long?) = Click(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = "Click",
        priority = 0,
        pressDuration = pressDurationMs,
        position = position,
    )

    private fun pause(durationMs: Long?) = Pause(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = "Pause",
        priority = 0,
        pauseDuration = durationMs,
    )

    private fun coordinates(x: Int, y: Int) =
        Position.Coordinates(x = CoordinatesValue.Literal(x), y = CoordinatesValue.Literal(y))

    private fun colorCondition() = ScreenCondition.Color(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        name = "Red pixel",
        threshold = 1,
        shouldBeDetected = true,
        priority = 0,
        color = CONDITION_COLOR,
        detectionArea = Rect(10, 10, 11, 11),
    )
}

private val ACTION_ID = Identifier(id = 1L)
private val EVENT_ID = Identifier(id = 10L)
private val CONDITION_ID = Identifier(id = 20L)
private const val CONDITION_COLOR = 0xFFFF0000.toInt()
