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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.gesture.editor

import android.graphics.Point
import android.graphics.PointF
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.GestureEditorTarget
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFinger
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFingerMotion
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.EditedDumbActionsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase.EditDumbGestureUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGesture
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGestureFinger
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbMove
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPress
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbRelease
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.gesture.toGestureDescription

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbGestureEditorViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockDumbActionBuilder: EditedDumbActionsBuilder = mockk {
        every { createNewDumbGestureMotionsFrom(RECORDED_FINGER) } returns RECORDED_MOTIONS
    }
    private val mockDumbEditionRepository: DumbEditionRepository = mockk {
        every { dumbActionBuilder } returns mockDumbActionBuilder
    }

    private lateinit var viewModel: DumbGestureEditorViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_allMotions() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        assertEquals(
            DumbGestureEditorUiState(
                gesture = GESTURE.toGestureDescription(),
                target = GestureEditorTarget.AllMotions(fingerIndex = 1),
                isRecordAvailable = true,
                isRecording = false,
                isGestureVisible = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun uiState_singleMotion_onlyItsWaypointIsEditable() = runUiStateTest(SINGLE_MOVE) {
        assertEquals(
            DumbGestureEditorUiState(
                gesture = GESTURE.toGestureDescription(singleEditableMotionId = MOVE_ID),
                target = GestureEditorTarget.SingleMotion(MOVE_ID),
                isRecordAvailable = false,
                isRecording = false,
                isGestureVisible = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun getEditedGesture_noEdition_initialGesture() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        assertEquals(GESTURE, viewModel.getEditedGesture())
    }

    @Test
    fun getTargetPosition_allMotions_null() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        assertNull(viewModel.getTargetPosition())
    }

    @Test
    fun getTargetPosition_singleMotion_motionPosition() = runUiStateTest(SINGLE_MOVE) {
        assertEquals(Point(540, 600), viewModel.getTargetPosition())
    }

    @Test
    fun getTargetPosition_singleMotion_updatedPosition() = runUiStateTest(SINGLE_MOVE) {
        viewModel.updateMotionPosition(fingerIndex = 0, motionId = MOVE_ID, x = 10, y = 20)

        assertEquals(Point(10, 20), viewModel.getTargetPosition())
    }

    @Test
    fun getTargetPosition_singleMotionNotPositionable_null() =
        runUiStateTest(singleMotion(RELEASE_ID)) {
            assertNull(viewModel.getTargetPosition())
        }

    @Test
    fun getTargetPosition_singleMotionNotFound_null() =
        runUiStateTest(singleMotion(Identifier(id = 999L))) {
            assertNull(viewModel.getTargetPosition())
        }

    @Test
    fun updateMotionPosition_gestureAndUiStateUpdated() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.updateMotionPosition(fingerIndex = 1, motionId = SECOND_PRESS_ID, x = 10, y = 20)

        val expected = GESTURE.copy(
            fingers = listOf(
                GESTURE.fingers[0],
                GESTURE.fingers[1].copy(
                    motions = listOf(testDumbPress(id = 20L, position = Point(10, 20)), testDumbRelease(id = 29L)),
                ),
            ),
        )
        assertEquals(expected, viewModel.getEditedGesture())
        assertEquals(expected.toGestureDescription(), viewModel.uiState.value.gesture)
    }

    @Test
    fun updateMotionPosition_otherFingerIndex_ignored() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.updateMotionPosition(fingerIndex = 0, motionId = SECOND_PRESS_ID, x = 10, y = 20)

        assertEquals(GESTURE, viewModel.getEditedGesture())
    }

    @Test
    fun startRecording_allMotions_recording() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.startRecording()

        assertTrue(viewModel.uiState.value.isRecording)
    }

    @Test
    fun startRecording_singleMotion_ignored() = runUiStateTest(SINGLE_MOVE) {
        viewModel.startRecording()

        assertFalse(viewModel.uiState.value.isRecording)
    }

    @Test
    fun startRecording_gestureHidden_ignored() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.toggleGestureVisibility()

        viewModel.startRecording()

        assertFalse(viewModel.uiState.value.isRecording)
    }

    @Test
    fun cancelRecording_notRecordingAnymore() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.startRecording()

        viewModel.cancelRecording()

        assertFalse(viewModel.uiState.value.isRecording)
        assertEquals(GESTURE, viewModel.getEditedGesture())
    }

    @Test
    fun setRecordedFinger_editedFingerMotionsReplaced() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.startRecording()

        viewModel.setRecordedFinger(RECORDED_FINGER)

        val expected = GESTURE.copy(
            fingers = listOf(GESTURE.fingers[0], GESTURE.fingers[1].copy(motions = RECORDED_MOTIONS)),
        )
        assertEquals(expected, viewModel.getEditedGesture())
        assertEquals(expected.toGestureDescription(), viewModel.uiState.value.gesture)
        assertFalse(viewModel.uiState.value.isRecording)
    }

    @Test
    fun setRecordedFinger_null_recordingStoppedAndGestureKept() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.startRecording()

        viewModel.setRecordedFinger(null)

        assertFalse(viewModel.uiState.value.isRecording)
        assertEquals(GESTURE, viewModel.getEditedGesture())
    }

    @Test
    fun setRecordedFinger_noMotions_recordingStoppedAndGestureKept() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.startRecording()

        viewModel.setRecordedFinger(RecordedGestureFinger(pressedAtMs = 0, motions = emptyList()))

        assertFalse(viewModel.uiState.value.isRecording)
        assertEquals(GESTURE, viewModel.getEditedGesture())
        verify(exactly = 0) { mockDumbActionBuilder.createNewDumbGestureMotionsFrom(any()) }
    }

    @Test
    fun setRecordedFinger_notRecording_ignored() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.setRecordedFinger(RECORDED_FINGER)

        assertEquals(GESTURE, viewModel.getEditedGesture())
    }

    @Test
    fun setRecordedFinger_singleMotion_ignored() = runUiStateTest(SINGLE_MOVE) {
        viewModel.startRecording()

        viewModel.setRecordedFinger(RECORDED_FINGER)

        assertEquals(GESTURE, viewModel.getEditedGesture())
    }

    @Test
    fun toggleGestureVisibility_hiddenThenVisible() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.toggleGestureVisibility()
        assertFalse(viewModel.uiState.value.isGestureVisible)

        viewModel.toggleGestureVisibility()
        assertTrue(viewModel.uiState.value.isGestureVisible)
    }

    @Test
    fun toggleGestureVisibility_whileRecording_ignored() = runUiStateTest(ALL_MOTIONS_OF_SECOND_FINGER) {
        viewModel.startRecording()

        viewModel.toggleGestureVisibility()

        assertTrue(viewModel.uiState.value.isGestureVisible)
    }

    /** The ui state is shared while subscribed: it is collected for the whole test. */
    private fun runUiStateTest(mode: DumbGestureEditorMode, testBody: suspend TestScope.() -> Unit) =
        runTest(testDispatcher) {
            viewModel = DumbGestureEditorViewModel(
                destination = DumbGestureEditorDestination(gesture = GESTURE, mode = mode),
                editDumbGesture = EditDumbGestureUseCase(mockDumbEditionRepository),
            )
            backgroundScope.launch { viewModel.uiState.collect {} }
            testBody()
        }
}

private val MOVE_ID = Identifier(id = 11L)
private val RELEASE_ID = Identifier(id = 19L)
private val SECOND_PRESS_ID = Identifier(id = 20L)

private val GESTURE: DumbAction.DumbGesture = testDumbGesture(
    testDumbGestureFinger(id = 1L, testDumbMove(id = MOVE_ID.databaseId)),
    testDumbGestureFinger(id = 2L, startTimeMs = 100),
)

private val ALL_MOTIONS_OF_SECOND_FINGER = DumbGestureEditorMode.AllMotions(fingerIndex = 1, onGestureEdited = {})
private val SINGLE_MOVE = singleMotion(MOVE_ID)

private fun singleMotion(motionId: Identifier): DumbGestureEditorMode =
    DumbGestureEditorMode.SingleMotion(motionId = motionId, onPositionConfirmed = {})

private val RECORDED_FINGER = RecordedGestureFinger(
    pressedAtMs = 0,
    motions = listOf(
        RecordedGestureFingerMotion.Press(PointF(1f, 2f)),
        RecordedGestureFingerMotion.Move(PointF(3f, 4f), moveToDurationMs = 100),
        RecordedGestureFingerMotion.Release,
    ),
)
private val RECORDED_MOTIONS = listOf(
    testDumbPress(id = 100L, position = Point(1, 2)),
    testDumbMove(id = 101L, position = Point(3, 4), durationMs = 100),
    testDumbRelease(id = 102L),
)
