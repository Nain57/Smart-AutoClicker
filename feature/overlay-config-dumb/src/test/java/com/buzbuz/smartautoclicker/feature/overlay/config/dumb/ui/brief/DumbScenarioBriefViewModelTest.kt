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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.brief

import android.content.Context
import android.graphics.Point
import android.graphics.PointF
import android.os.Build

import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.dumb.engine.DumbEngine
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGesture
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFinger
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFingerMotion
import com.buzbuz.smartautoclicker.core.ui.model.toGestureDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.EditedDumbActionsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase.GetEditedDumbActionsDetailsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGesture
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGestureFinger
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbMove
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbScenario
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.toDumbActionDetails
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.gesture.toGestureDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection.DumbActionType

import io.mockk.Deregisterable
import io.mockk.every
import io.mockk.mockk
import io.mockk.registerInstanceFactory
import io.mockk.slot
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbScenarioBriefViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val editedScenario = MutableStateFlow<DumbScenario?>(null)
    private val isEngineRunning = MutableStateFlow(false)
    private val actionsToCopy = MutableStateFlow<List<DumbAction>>(emptyList())

    private val mockActionsBuilder: EditedDumbActionsBuilder = mockk()
    private val mockDumbEditionRepository: DumbEditionRepository = mockk(relaxed = true) {
        every { editedDumbScenario } returns this@DumbScenarioBriefViewModelTest.editedScenario
        every { actionsToCopy } returns this@DumbScenarioBriefViewModelTest.actionsToCopy
        every { dumbActionBuilder } returns mockActionsBuilder
        every { updateDumbActions(any()) } answers { setActions(firstArg()) }
        every { addNewDumbAction(any(), any()) } answers {
            setActions(actions().toMutableList().apply { add(secondArg<Int?>() ?: size, firstArg()) })
        }
        every { deleteDumbAction(any()) } answers { setActions(actions() - firstArg<DumbAction>()) }
    }
    private val mockDumbEngine: DumbEngine = mockk(relaxed = true) {
        every { isRunning } returns isEngineRunning
    }

    private lateinit var context: Context
    private lateinit var viewModel: DumbScenarioBriefViewModel

    /**
     * Matching a `() -> Unit` argument needs a placeholder instance of Function0. Under Robolectric, MockK's
     * proxy for it can fail and fall back to instantiating the interface itself, depending on test order.
     */
    private lateinit var listenerFactory: Deregisterable

    @Before
    fun setUp() {
        listenerFactory = registerInstanceFactory<() -> Unit> { object : () -> Unit { override fun invoke() = Unit } }
        Dispatchers.setMain(testDispatcher)
        context = RuntimeEnvironment.getApplication()
        viewModel = DumbScenarioBriefViewModel(
            dumbEditionRepository = mockDumbEditionRepository,
            dumbEngine = mockDumbEngine,
            getEditedDumbActionsDetails = GetEditedDumbActionsDetailsUseCase(context, mockDumbEditionRepository),
        )
    }

    @After
    fun tearDown() {
        listenerFactory.deregister()
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_noEditedScenario_isNull() = runUiStateTest {
        assertNull(viewModel.uiState.value)
    }

    @Test
    fun uiState_actionsWithFirstFocused() = runUiStateTest {
        val click = testDumbClick()
        val pause = testDumbPause()
        setActions(listOf(click, pause))

        assertEquals(
            DumbScenarioBriefUiState(
                actions = listOf(click, pause).map { it.toDumbActionDetails(context, withPositions = false) },
                focusedIndex = 0,
                visualization = DumbActionBriefVisualization.Click(PointF(), click.pressDurationMs),
                mode = DumbScenarioBriefMode.IDLE,
                isCopyAvailable = false,
            ),
            uiState(),
        )
    }

    @Test
    fun uiState_noActions_noVisualization() = runUiStateTest {
        setActions(emptyList())

        assertEquals(0, uiState().focusedIndex)
        assertNull(uiState().visualization)
    }

    @Test
    fun setFocusedIndex_focusedActionIsVisualized() = runUiStateTest {
        val gesture = testDumbGesture(testDumbGestureFinger(1, testDumbMove(11)))
        setActions(listOf(testDumbClick(), testDumbPause(), gesture))

        viewModel.setFocusedIndex(1)
        assertEquals(DumbActionBriefVisualization.Pause(1000), uiState().visualization)

        viewModel.setFocusedIndex(2)
        assertEquals(DumbActionBriefVisualization.Gesture(gesture.toGestureDescription()), uiState().visualization)
    }

    @Test
    fun uiState_focusedActionDeleted_focusKeptInBounds() = runUiStateTest {
        val pause = testDumbPause()
        setActions(listOf(testDumbClick(), pause))
        viewModel.setFocusedIndex(1)

        viewModel.deleteAction(1)

        assertEquals(0, uiState().focusedIndex)
        verify { mockDumbEditionRepository.deleteDumbAction(pause) }
    }

    @Test
    fun deleteAction_unknownIndex_nothingDeleted() = runUiStateTest {
        setActions(listOf(testDumbClick()))

        viewModel.deleteAction(3)

        verify(exactly = 0) { mockDumbEditionRepository.deleteDumbAction(any()) }
    }

    @Test
    fun getAction_returnsActionAtIndex() {
        val pause = testDumbPause()
        setActions(listOf(testDumbClick(), pause))

        assertEquals(pause, viewModel.getAction(1))
        assertNull(viewModel.getAction(2))
    }

    @Test
    fun moveAction_movedActionStaysFocused() = runUiStateTest {
        val click = testDumbClick()
        val pause = testDumbPause()
        val gesture = testDumbGesture()
        setActions(listOf(click, pause, gesture))

        viewModel.moveAction(0, 2)

        verify { mockDumbEditionRepository.updateDumbActions(listOf(pause, gesture, click)) }
        assertEquals(2, uiState().focusedIndex)
    }

    @Test
    fun moveAction_outOfBounds_ignored() = runUiStateTest {
        setActions(listOf(testDumbClick(), testDumbPause()))

        viewModel.moveAction(0, 2)
        viewModel.moveAction(1, 1)

        verify(exactly = 0) { mockDumbEditionRepository.updateDumbActions(any()) }
    }

    @Test
    fun updateDumbAction_updatesRepositoryAction() {
        val pause = testDumbPause()

        viewModel.updateDumbAction(pause)

        verify { mockDumbEditionRepository.updateDumbAction(pause) }
    }

    @Test
    fun playAction_screenIsLeftToTheActionUntilItsCompletion() = runUiStateTest {
        val pause = testDumbPause()
        setActions(listOf(testDumbClick(), pause))
        val completionListener = slot<() -> Unit>()
        every { mockDumbEngine.tryDumbAction(any(), capture(completionListener)) } returns Unit

        viewModel.playAction(1)
        assertEquals(DumbScenarioBriefMode.ACTION_TESTING, uiState().mode)
        verify(exactly = 0) { mockDumbEngine.tryDumbAction(any(), any()) }

        advanceTimeBy(501)
        verify { mockDumbEngine.tryDumbAction(pause, any()) }
        assertEquals(DumbScenarioBriefMode.ACTION_TESTING, uiState().mode)

        completionListener.captured()
        assertEquals(DumbScenarioBriefMode.IDLE, uiState().mode)
    }

    @Test
    fun playAction_unknownIndex_nothingPlayed() = runUiStateTest {
        setActions(listOf(testDumbClick()))

        viewModel.playAction(1)
        advanceTimeBy(501)

        assertEquals(DumbScenarioBriefMode.IDLE, uiState().mode)
        verify(exactly = 0) { mockDumbEngine.tryDumbAction(any(), any()) }
    }

    @Test
    fun uiState_engineRunning_actionTesting() = runUiStateTest {
        setActions(listOf(testDumbClick()))

        isEngineRunning.value = true
        assertEquals(DumbScenarioBriefMode.ACTION_TESTING, uiState().mode)

        isEngineRunning.value = false
        assertEquals(DumbScenarioBriefMode.IDLE, uiState().mode)
    }

    @Test
    fun stopAction_running_stopsEngine() {
        isEngineRunning.value = true

        assertTrue(viewModel.stopAction())
        verify { mockDumbEngine.stopDumbScenario() }
    }

    @Test
    fun stopAction_notRunning_nothingStopped() {
        assertFalse(viewModel.stopAction())
        verify(exactly = 0) { mockDumbEngine.stopDumbScenario() }
    }

    @Test
    fun gestureCapture_gestureBeingRecordedIsVisualized() = runUiStateTest {
        setActions(listOf(testDumbPause()))

        viewModel.startGestureCapture()
        assertEquals(DumbScenarioBriefMode.GESTURE_CAPTURE, uiState().mode)
        assertNull(uiState().visualization)

        viewModel.updateRecordedGesture(RECORDED_CLICK)
        assertEquals(DumbActionBriefVisualization.Click(PointF(10f, 20f), 80), uiState().visualization)
    }

    @Test
    fun updateRecordedGesture_noCapture_ignored() = runUiStateTest {
        setActions(listOf(testDumbPause()))

        viewModel.updateRecordedGesture(RECORDED_CLICK)

        assertEquals(DumbActionBriefVisualization.Pause(1000), uiState().visualization)
    }

    @Test
    fun uiState_actionsToCopy_copyAvailable() = runUiStateTest {
        setActions(emptyList())
        actionsToCopy.value = listOf(testDumbClick())

        assertTrue(uiState().isCopyAvailable)
    }

    @Test
    fun createNewDumbAction_createsActionOfType() {
        val pause = testDumbPause()
        every { mockActionsBuilder.createNewDumbPause(context) } returns pause

        assertEquals(pause, viewModel.createNewDumbAction(context, DumbActionType.PAUSE))
    }

    @Test
    fun addNewDumbAction_insertedAfterFocusedAndFocused() = runUiStateTest {
        val newPause = testDumbPause(id = 10L, name = "New")
        setActions(listOf(testDumbClick(id = 1L), testDumbClick(id = 2L), testDumbClick(id = 3L)))
        viewModel.setFocusedIndex(1)

        viewModel.addNewDumbAction(newPause)

        verify { mockDumbEditionRepository.addNewDumbAction(newPause, 2) }
        assertEquals(2, uiState().focusedIndex)
        assertEquals(DumbActionBriefVisualization.Pause(newPause.pauseDurationMs), uiState().visualization)
    }

    @Test
    fun addNewDumbAction_noActions_addedFirst() = runUiStateTest {
        val newPause = testDumbPause(id = 10L)
        setActions(emptyList())

        viewModel.addNewDumbAction(newPause)

        verify { mockDumbEditionRepository.addNewDumbAction(newPause, 0) }
        assertEquals(0, uiState().focusedIndex)
    }

    @Test
    fun addNewDumbAction_afterRecordedAction_insertedAfterIt() = runUiStateTest {
        val recordedClick = testDumbClick(id = 10L, name = "Recorded")
        val newPause = testDumbPause(id = 11L, name = "New")
        every { mockActionsBuilder.createNewDumbClick(context, Point(10, 20)) } returns recordedClick
        setActions(listOf(testDumbPause(id = 1L), testDumbPause(id = 2L)))
        viewModel.startGestureCapture()
        viewModel.endGestureCapture(context, RECORDED_CLICK)

        viewModel.addNewDumbAction(newPause)

        verify { mockDumbEditionRepository.addNewDumbAction(newPause, 2) }
        assertEquals(2, uiState().focusedIndex)
    }

    @Test
    fun endGestureCapture_recordedClick_insertedAfterFocusedAndFocused() = runUiStateTest {
        val recordedClick = testDumbClick(id = 10L, name = "Recorded")
        every { mockActionsBuilder.createNewDumbClick(context, Point(10, 20)) } returns recordedClick
        setActions(listOf(testDumbPause(id = 1L), testDumbPause(id = 2L), testDumbPause(id = 3L)))
        viewModel.setFocusedIndex(1)

        viewModel.startGestureCapture()
        viewModel.endGestureCapture(context, RECORDED_CLICK)

        verify { mockDumbEditionRepository.addNewDumbAction(recordedClick, 2) }
        assertEquals(2, uiState().focusedIndex)
    }

    @Test
    fun endGestureCapture_recordedClick_addedAndFocused() = runUiStateTest {
        val recordedClick = testDumbClick(id = 10L, name = "Recorded")
        every { mockActionsBuilder.createNewDumbClick(context, Point(10, 20)) } returns recordedClick
        setActions(listOf(testDumbPause()))

        viewModel.startGestureCapture()
        viewModel.endGestureCapture(context, RECORDED_CLICK)

        verify { mockDumbEditionRepository.addNewDumbAction(recordedClick, 1) }
        assertEquals(DumbScenarioBriefMode.IDLE, uiState().mode)
        assertEquals(1, uiState().focusedIndex)
        assertEquals(
            DumbActionBriefVisualization.Click(PointF(), recordedClick.pressDurationMs),
            uiState().visualization,
        )
    }

    @Test
    fun endGestureCapture_recordedGesture_addedAsGesture() = runUiStateTest {
        val recordedFingers = listOf(
            RecordedGestureFinger(
                pressedAtMs = 0L,
                motions = listOf(
                    RecordedGestureFingerMotion.Press(PointF(10f, 20f)),
                    RecordedGestureFingerMotion.Move(PointF(30f, 40f), moveToDurationMs = 100L),
                    RecordedGestureFingerMotion.Release,
                ),
            ),
        )
        val recordedGesture = testDumbGesture(testDumbGestureFinger(1L, testDumbMove(11L)), id = 10L)
        every { mockActionsBuilder.createNewDumbGesture(context, recordedFingers) } returns recordedGesture
        setActions(emptyList())

        viewModel.startGestureCapture()
        viewModel.updateRecordedGesture(RecordedGesture.Gesture(recordedFingers))
        assertEquals(
            DumbActionBriefVisualization.Gesture(recordedFingers.toGestureDescription()),
            uiState().visualization,
        )

        viewModel.endGestureCapture(context, RecordedGesture.Gesture(recordedFingers))
        verify { mockDumbEditionRepository.addNewDumbAction(recordedGesture, 0) }
    }

    @Test
    fun endGestureCapture_invalidRecordedGesture_nothingAdded() = runUiStateTest {
        val recordedFingers = listOf(
            RecordedGestureFinger(
                pressedAtMs = 0L,
                motions = listOf(
                    RecordedGestureFingerMotion.Press(PointF(10f, 20f)),
                    RecordedGestureFingerMotion.Move(PointF(30f, 40f), moveToDurationMs = 0L),
                    RecordedGestureFingerMotion.Release,
                ),
            ),
        )
        val invalidGesture = testDumbGesture(testDumbGestureFinger(1L, testDumbMove(11L, durationMs = 0L)), id = 10L)
        every { mockActionsBuilder.createNewDumbGesture(context, recordedFingers) } returns invalidGesture
        setActions(listOf(testDumbPause()))

        viewModel.startGestureCapture()
        viewModel.endGestureCapture(context, RecordedGesture.Gesture(recordedFingers))

        verify(exactly = 0) { mockDumbEditionRepository.addNewDumbAction(any(), any()) }
        assertEquals(DumbScenarioBriefMode.IDLE, uiState().mode)
        assertEquals(DumbActionBriefVisualization.Pause(1000), uiState().visualization)
    }

    @Test
    fun endGestureCapture_nothingRecorded_nothingAdded() = runUiStateTest {
        setActions(listOf(testDumbPause()))

        viewModel.startGestureCapture()
        viewModel.endGestureCapture(context, null)

        verify(exactly = 0) { mockDumbEditionRepository.addNewDumbAction(any(), any()) }
        assertEquals(DumbScenarioBriefMode.IDLE, uiState().mode)
        assertEquals(DumbActionBriefVisualization.Pause(1000), uiState().visualization)
    }

    @Test
    fun endGestureCapture_noCapture_ignored() = runUiStateTest {
        setActions(listOf(testDumbPause()))

        viewModel.endGestureCapture(context, RECORDED_CLICK)

        verify(exactly = 0) { mockDumbEditionRepository.addNewDumbAction(any(), any()) }
    }

    @Test
    fun cancelGestureCapture_focusedActionIsVisualized() = runUiStateTest {
        setActions(listOf(testDumbPause()))

        viewModel.startGestureCapture()
        viewModel.updateRecordedGesture(RECORDED_CLICK)
        viewModel.cancelGestureCapture()

        assertEquals(DumbScenarioBriefMode.IDLE, uiState().mode)
        assertEquals(DumbActionBriefVisualization.Pause(1000), uiState().visualization)
    }

    private fun actions(): List<DumbAction> =
        editedScenario.value?.dumbActions ?: emptyList()

    private fun setActions(actions: List<DumbAction>) {
        editedScenario.value = testDumbScenario(actions = actions)
    }

    private fun uiState(): DumbScenarioBriefUiState =
        checkNotNull(viewModel.uiState.value)

    /** The ui state is shared while subscribed: it is collected for the whole test. */
    private fun runUiStateTest(testBody: suspend TestScope.() -> Unit) = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        testBody()
    }
}

private val RECORDED_CLICK = RecordedGesture.Click(position = PointF(10f, 20f), durationMs = 80)
