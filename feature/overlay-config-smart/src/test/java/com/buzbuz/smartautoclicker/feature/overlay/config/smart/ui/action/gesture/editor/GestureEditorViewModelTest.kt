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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.editor

import android.content.Context
import android.graphics.Point
import android.graphics.PointF
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.GestureEditorTarget
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFinger
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFingerMotion
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditGestureUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetGestureDescriptionUseCase

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GestureEditorViewModelTest {

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk()
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()
    private val mockBitmapRepository: BitmapRepository = mockk()

    private lateinit var context: Context
    private lateinit var viewModel: GestureEditorViewModel

    private var nextMotionId = NEW_ID

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockDisplayConfigManager.displayConfig } returns mockk { every { sizePx } returns Point(1080, 2400) }
        every { mockEditedItemsBuilder.newMotionIdentifier() } answers { Identifier(id = nextMotionId++) }
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.getEditedEventScreenConditions() } returns listOf(colorCondition())
        every { mockEditionState.getEditedEvent() } returns null
        every { mockEditionState.getAllEditedCounters() } returns emptyList()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `all motions edits the finger and can record a new one`() = runTest {
        createViewModel(allMotions(fingerIndex = 1))
        collectUiState()

        val uiState = viewModel.uiState.value
        assertEquals(GestureEditorTarget.AllMotions(fingerIndex = 1), uiState.target)
        assertTrue(uiState.isRecordAvailable)
        assertFalse(uiState.isRecording)
        assertTrue(uiState.isGestureVisible)
        assertEquals(
            listOf(PointF(100f, 200f), PointF(300f, 400f)),
            uiState.gesture?.fingers?.first()?.waypoints?.map { it.position },
        )
    }

    @Test
    fun `single motion only edits its motion and can't record`() = runTest {
        createViewModel(singleMotion(Identifier(id = MOVE_ID)))
        collectUiState()

        val uiState = viewModel.uiState.value
        assertEquals(GestureEditorTarget.SingleMotion(Identifier(id = MOVE_ID)), uiState.target)
        assertFalse(uiState.isRecordAvailable)
        assertEquals(
            listOf(false, true),
            uiState.gesture?.fingers?.first()?.waypoints?.map { it.isEditable },
        )
    }

    @Test
    fun `dragged position replaces the condition with literal coordinates`() = runTest {
        createViewModel(allMotions(), gesture = gesture(pressPosition = Position.Condition(ConditionTarget.Specific(CONDITION_ID))))
        collectUiState()

        viewModel.updateMotionPosition(fingerIndex = 0, motionId = Identifier(id = PRESS_ID), x = 50, y = 60)

        assertEquals(coordinates(50, 60), editedPosition(viewModel.getEditedGesture(), PRESS_ID))
        assertEquals(PointF(50f, 60f), viewModel.uiState.value.gesture?.fingers?.first()?.waypoints?.first()?.position)
    }

    @Test
    fun `edited gesture is the initial one until edited`() = runTest {
        val gesture = gesture()
        createViewModel(allMotions(), gesture = gesture)

        assertSame(gesture, viewModel.getEditedGesture())
    }

    @Test
    fun `target position is the displayed position of the motion`() = runTest {
        createViewModel(
            singleMotion(Identifier(id = PRESS_ID)),
            gesture = gesture(pressPosition = Position.Condition(ConditionTarget.Specific(CONDITION_ID))),
        )
        collectUiState()

        assertEquals(Point(200, 300), viewModel.getTargetPosition())

        viewModel.updateMotionPosition(fingerIndex = 0, motionId = Identifier(id = PRESS_ID), x = 10, y = 20)
        assertEquals(Point(10, 20), viewModel.getTargetPosition())
    }

    @Test
    fun `target position is null in all motions`() = runTest {
        createViewModel(allMotions())
        collectUiState()

        assertNull(viewModel.getTargetPosition())
    }

    @Test
    fun `recording is started and cancelled`() = runTest {
        createViewModel(allMotions())
        collectUiState()

        viewModel.startRecording()
        assertTrue(viewModel.uiState.value.isRecording)

        viewModel.cancelRecording()
        assertFalse(viewModel.uiState.value.isRecording)
    }

    @Test
    fun `recording is not available in single motion or while the gesture is hidden`() = runTest {
        createViewModel(singleMotion(Identifier(id = PRESS_ID)))
        collectUiState()
        viewModel.startRecording()
        assertFalse(viewModel.uiState.value.isRecording)

        createViewModel(allMotions())
        collectUiState()
        viewModel.toggleGestureVisibility()
        viewModel.startRecording()
        assertFalse(viewModel.uiState.value.isRecording)
    }

    @Test
    fun `recorded finger replaces the motions of the edited finger`() = runTest {
        createViewModel(allMotions(fingerIndex = 1))
        collectUiState()

        viewModel.startRecording()
        viewModel.setRecordedFinger(
            RecordedGestureFinger(
                pressedAtMs = 0L,
                motions = listOf(
                    RecordedGestureFingerMotion.Press(PointF(10.4f, 20.6f)),
                    RecordedGestureFingerMotion.Move(PointF(30f, 40f), moveToDurationMs = 150L),
                    RecordedGestureFingerMotion.Wait(waitDurationMs = 80L),
                    RecordedGestureFingerMotion.Release,
                ),
            )
        )

        assertFalse(viewModel.uiState.value.isRecording)
        val editedGesture = viewModel.getEditedGesture()
        assertEquals(gesture().fingers.first(), editedGesture.fingers.first())
        assertEquals(
            finger(id = 2L, startTimeMs = FINGER_START_TIME_MS).copy(
                motions = listOf(
                    GestureFingerMotion.Press(Identifier(id = NEW_ID), coordinates(10, 21), coordinates(0, 0)),
                    GestureFingerMotion.Move(Identifier(id = NEW_ID + 1), coordinates(30, 40), coordinates(0, 0), 150L),
                    GestureFingerMotion.Wait(Identifier(id = NEW_ID + 2), durationMs = 80L),
                    GestureFingerMotion.Release(Identifier(id = NEW_ID + 3)),
                ),
            ),
            editedGesture.fingers[1],
        )
    }

    @Test
    fun `nothing recorded keeps the gesture and stops recording`() = runTest {
        val gesture = gesture()
        createViewModel(allMotions(), gesture = gesture)
        collectUiState()

        viewModel.startRecording()
        viewModel.setRecordedFinger(null)

        assertFalse(viewModel.uiState.value.isRecording)
        assertSame(gesture, viewModel.getEditedGesture())
    }

    @Test
    fun `recorded finger is ignored once the recording is cancelled`() = runTest {
        val gesture = gesture()
        createViewModel(allMotions(), gesture = gesture)
        collectUiState()

        viewModel.startRecording()
        viewModel.cancelRecording()
        viewModel.setRecordedFinger(
            RecordedGestureFinger(
                pressedAtMs = 0L,
                motions = listOf(RecordedGestureFingerMotion.Press(PointF(1f, 1f)), RecordedGestureFingerMotion.Release),
            )
        )

        assertSame(gesture, viewModel.getEditedGesture())
    }

    @Test
    fun `gesture visibility is toggled, except while recording`() = runTest {
        createViewModel(allMotions())
        collectUiState()

        viewModel.toggleGestureVisibility()
        assertFalse(viewModel.uiState.value.isGestureVisible)
        viewModel.toggleGestureVisibility()
        assertTrue(viewModel.uiState.value.isGestureVisible)

        viewModel.startRecording()
        viewModel.toggleGestureVisibility()
        assertTrue(viewModel.uiState.value.isGestureVisible)
    }

    private fun createViewModel(mode: GestureEditorMode, gesture: Gesture = gesture()) {
        viewModel = GestureEditorViewModel(
            destination = GestureEditorDestination(gesture, mode),
            editionRepository = mockEditionRepository,
            editGesture = EditGestureUseCase(mockEditionRepository),
            getGestureDescription = GetGestureDescriptionUseCase(
                context = context,
                editionRepository = mockEditionRepository,
                displayConfigManager = mockDisplayConfigManager,
                bitmapRepository = mockBitmapRepository,
            ),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun allMotions(fingerIndex: Int = 0) =
        GestureEditorMode.AllMotions(fingerIndex = fingerIndex, onGestureEdited = {})

    private fun singleMotion(motionId: Identifier) =
        GestureEditorMode.SingleMotion(motionId = motionId, onPositionConfirmed = {})

    private fun editedPosition(gesture: Gesture, motionId: Long): Position? =
        when (val motion = gesture.fingers.first().motions.find { it.id.databaseId == motionId }) {
            is GestureFingerMotion.Press -> motion.position
            is GestureFingerMotion.Move -> motion.position
            else -> null
        }

    private fun gesture(pressPosition: Position = coordinates(100, 200)) = Gesture(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = "Swipe",
        priority = 0,
        fingers = listOf(
            finger(id = 1L, pressPosition = pressPosition),
            finger(id = 2L, startTimeMs = FINGER_START_TIME_MS),
        ),
    )

    private fun finger(id: Long, startTimeMs: Long = 0L, pressPosition: Position = coordinates(100, 200)) =
        GestureFinger(
            id = Identifier(id = id),
            startTimeMs = startTimeMs,
            motions = listOf(
                GestureFingerMotion.Press(Identifier(id = PRESS_ID), pressPosition, coordinates(0, 0)),
                GestureFingerMotion.Move(Identifier(id = MOVE_ID), coordinates(300, 400), coordinates(0, 0), 200L),
                GestureFingerMotion.Release(Identifier(id = RELEASE_ID)),
            ),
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
        color = 0xFFFF0000.toInt(),
        detectionArea = Rect(100, 200, 300, 400),
    )
}

private val EVENT_ID = Identifier(id = 10L)
private val CONDITION_ID = Identifier(id = 20L)
private const val PRESS_ID = 100L
private const val MOVE_ID = 101L
private const val RELEASE_ID = 102L
private const val NEW_ID = 200L
private const val FINGER_START_TIME_MS = 50L
