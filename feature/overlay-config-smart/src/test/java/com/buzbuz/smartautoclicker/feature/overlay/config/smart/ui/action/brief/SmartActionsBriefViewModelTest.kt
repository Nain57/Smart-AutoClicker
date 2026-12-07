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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.brief

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.core.processing.domain.model.DetectionState
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGesture
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFinger
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFingerMotion
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionBriefVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetActionBriefVisualizationUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.availability.IsActionCopyAvailableUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.CreateNewActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetActionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetEditedEventActionsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestAndroidApplicationsRepository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder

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
class SmartActionsBriefViewModelTest {

    private val eventStateFlow = MutableStateFlow(EditedElementState<Event>(null, hasChanged = false, canBeSaved = true))
    private val actionsStateFlow = MutableStateFlow(actionsState(emptyList()))
    private val detectionStateFlow = MutableStateFlow(DetectionState.INACTIVE)
    private val tutorialStateFlow = MutableStateFlow<TutorialState>(TutorialState.Stopped)
    private val isCopyAvailableFlow = MutableStateFlow(false)

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockSmartProcessingRepository: SmartProcessingRepository = mockk(relaxed = true)
    private val mockGetActionBriefVisualization: GetActionBriefVisualizationUseCase = mockk()
    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()
    private val mockTutorialRepository: TutorialRepository = mockk()
    private val mockIsActionCopyAvailable: IsActionCopyAvailableUseCase = mockk()
    private val mockCreateNewAction: CreateNewActionUseCase = mockk()

    private lateinit var context: Context
    private lateinit var viewModel: SmartActionsBriefViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.editedEventState } returns eventStateFlow
        every { mockEditionState.editedEventActionsState } returns actionsStateFlow
        every { mockEditionState.getEditedEventActions<Action>() } answers { actionsStateFlow.value.value }
        every { mockEditionRepository.updateActionsOrder(any()) } answers {
            actionsStateFlow.value = actionsState(firstArg())
        }
        every { mockSmartProcessingRepository.detectionState } returns detectionStateFlow
        every { mockTutorialRepository.tutorialState } returns tutorialStateFlow
        every { mockIsActionCopyAvailable() } returns isCopyAvailableFlow
        coEvery { mockGetActionBriefVisualization(any()) } answers { visualizationOf(firstArg()) }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `actions are displayed with the initial focused one`() = runTest {
        val actions = listOf(pause(id = 1), pause(id = 2))
        createViewModel(actions, initialFocusedIndex = 1)
        collectUiState()

        val uiState = uiState()
        assertEquals(actions.map { it.id }, uiState.actions.map { it.id })
        assertEquals(1, uiState.focusedIndex)
        assertEquals(visualizationOf(actions[1]), uiState.visualization)
        assertEquals(SmartActionsBriefMode.IDLE, uiState.mode)
    }

    @Test
    fun `initial focused index is kept in the actions bounds`() = runTest {
        createViewModel(listOf(pause(id = 1), pause(id = 2)), initialFocusedIndex = 5)
        collectUiState()

        assertEquals(1, uiState().focusedIndex)
    }

    @Test
    fun `no actions have no visualization`() = runTest {
        createViewModel(emptyList(), initialFocusedIndex = 3)
        collectUiState()

        assertTrue(uiState().actions.isEmpty())
        assertEquals(0, uiState().focusedIndex)
        assertNull(uiState().visualization)
    }

    @Test
    fun `invalid actions are in error`() = runTest {
        createViewModel(emptyList())
        actionsStateFlow.value = actionsState(
            actions = listOf(pause(id = 1), pause(id = 2)),
            itemValidity = listOf(true, false),
        )
        collectUiState()

        assertEquals(listOf(false, true), uiState().actions.map { it.isInError })
    }

    @Test
    fun `auto hide is disabled while a tutorial is running`() = runTest {
        createViewModel(listOf(pause(id = 1)))
        collectUiState()
        assertTrue(uiState().isAutoHideEnabled)

        tutorialStateFlow.value = TutorialState.Started(
            tutorial = mockk(),
            isCompleted = false,
            isCurrentStepStarted = true,
            currentStep = null,
        )

        assertFalse(uiState().isAutoHideEnabled)
    }

    @Test
    fun `copy is available when there are actions to copy`() = runTest {
        createViewModel(listOf(pause(id = 1)))
        collectUiState()
        assertFalse(uiState().isCopyAvailable)

        isCopyAvailableFlow.value = true
        assertTrue(uiState().isCopyAvailable)
    }

    @Test
    fun `new action is created with the selected type`() {
        val newAction = click(id = 1)
        every { mockCreateNewAction(context, ActionType.CLICK) } returns newAction
        createViewModel(emptyList())

        assertSame(newAction, viewModel.createNewAction(context, ActionType.CLICK))
    }

    @Test
    fun `focused action is visualized`() = runTest {
        val actions = listOf(pause(id = 1), pause(id = 2))
        createViewModel(actions)
        collectUiState()
        assertEquals(visualizationOf(actions[0]), uiState().visualization)

        viewModel.setFocusedIndex(1)

        assertEquals(1, uiState().focusedIndex)
        assertEquals(visualizationOf(actions[1]), uiState().visualization)
    }

    @Test
    fun `action at index is returned`() = runTest {
        val actions = listOf(pause(id = 1), pause(id = 2))
        createViewModel(actions)

        assertSame(actions[1], viewModel.getAction(1))
        assertNull(viewModel.getAction(2))
    }

    @Test
    fun `action edition is started`() = runTest {
        val action = pause(id = 1)
        createViewModel(listOf(action))

        viewModel.startActionEdition(action)

        verify { mockEditionRepository.startActionEdition(action) }
    }

    @Test
    fun `new action is inserted after the focused one and focused`() = runTest {
        val actions = listOf(pause(id = 1), pause(id = 2), pause(id = 3))
        val newClick = click(id = 5)
        createViewModel(actions, initialFocusedIndex = 1)
        collectUiState()

        viewModel.startActionEdition(newClick)
        verify { mockEditionRepository.startActionEdition(newClick, 2) }

        actionsStateFlow.value = actionsState(listOf(actions[0], actions[1], newClick, actions[2]))
        assertEquals(2, uiState().focusedIndex)
        assertEquals(visualizationOf(newClick), uiState().visualization)
    }

    @Test
    fun `new action is inserted first when there are no actions`() = runTest {
        val newClick = click(id = 5)
        createViewModel(emptyList())

        viewModel.startActionEdition(newClick)

        verify { mockEditionRepository.startActionEdition(newClick, 0) }
    }

    @Test
    fun `moved action stays focused`() = runTest {
        val actions = listOf(pause(id = 1), pause(id = 2), pause(id = 3))
        createViewModel(actions)
        collectUiState()

        viewModel.moveAction(from = 0, to = 2)

        verify { mockEditionRepository.updateActionsOrder(listOf(actions[1], actions[2], actions[0])) }
        assertEquals(2, uiState().focusedIndex)
        assertEquals(visualizationOf(actions[0]), uiState().visualization)
    }

    @Test
    fun `action is not moved out of the actions bounds`() = runTest {
        createViewModel(listOf(pause(id = 1), pause(id = 2)))

        viewModel.moveAction(from = 1, to = 2)
        viewModel.moveAction(from = 1, to = 1)

        verify(exactly = 0) { mockEditionRepository.updateActionsOrder(any()) }
    }

    @Test
    fun `deleted action is removed from the edition`() = runTest {
        val actions = listOf(pause(id = 1), pause(id = 2))
        createViewModel(actions)

        viewModel.deleteAction(1)

        verifyOrder {
            mockEditionRepository.startActionEdition(actions[1])
            mockEditionRepository.deleteEditedAction()
        }
    }

    @Test
    fun `unknown action is not deleted`() = runTest {
        createViewModel(listOf(pause(id = 1)))

        viewModel.deleteAction(3)

        verify(exactly = 0) { mockEditionRepository.deleteEditedAction() }
    }

    @Test
    fun `action is tried once the menu is hidden`() = runTest {
        val scenario = mockk<Scenario>()
        val actions = listOf(pause(id = 1), pause(id = 2))
        every { mockEditionState.getScenario() } returns scenario
        createViewModel(actions)

        viewModel.playAction(context, 1)
        coVerify(exactly = 0) { mockSmartProcessingRepository.tryAction(any(), any(), any()) }

        advanceTimeBy(501)
        coVerify { mockSmartProcessingRepository.tryAction(context, scenario, actions[1]) }
    }

    @Test
    fun `screen is left to the tested action`() = runTest {
        createViewModel(listOf(pause(id = 1)))
        collectUiState()

        detectionStateFlow.value = DetectionState.DETECTING
        assertEquals(SmartActionsBriefMode.ACTION_TESTING, uiState().mode)

        detectionStateFlow.value = DetectionState.INACTIVE
        assertEquals(SmartActionsBriefMode.IDLE, uiState().mode)
    }

    @Test
    fun `tested action is stopped`() = runTest {
        createViewModel(listOf(pause(id = 1)))
        every { mockSmartProcessingRepository.isRunning() } returns true

        assertTrue(viewModel.stopAction())
        verify { mockSmartProcessingRepository.stopDetection() }
    }

    @Test
    fun `nothing is stopped when no action is tested`() = runTest {
        createViewModel(listOf(pause(id = 1)))
        every { mockSmartProcessingRepository.isRunning() } returns false

        assertFalse(viewModel.stopAction())
        verify(exactly = 0) { mockSmartProcessingRepository.stopDetection() }
    }

    @Test
    fun `gesture being recorded is visualized`() = runTest {
        createViewModel(listOf(pause(id = 1)))
        collectUiState()

        viewModel.startGestureCapture()
        assertEquals(SmartActionsBriefMode.GESTURE_CAPTURE, uiState().mode)
        assertNull(uiState().visualization)

        viewModel.updateRecordedGesture(RECORDED_CLICK)
        assertEquals(
            ActionBriefVisualization.Click(position = RECORDED_CLICK.position, pressDurationMs = RECORDED_CLICK.durationMs),
            uiState().visualization,
        )
    }

    @Test
    fun `recorded gesture is ignored when no capture is started`() = runTest {
        val actions = listOf(pause(id = 1))
        createViewModel(actions)
        collectUiState()

        viewModel.updateRecordedGesture(RECORDED_CLICK)

        assertEquals(visualizationOf(actions[0]), uiState().visualization)
    }

    @Test
    fun `recorded click is added as a new action after the focused one`() = runTest {
        val newClick = click(id = 5)
        every { mockEditionRepository.editedItemsBuilder.createNewClick(context) } returns newClick
        createViewModel(listOf(pause(id = 1), pause(id = 2), pause(id = 3)), initialFocusedIndex = 1)
        viewModel.startGestureCapture()

        viewModel.endGestureCapture(context, RECORDED_CLICK)

        val expectedClick = newClick.copy(
            position = coordinates(RECORDED_CLICK.position.x.toInt(), RECORDED_CLICK.position.y.toInt()),
            pressDuration = RECORDED_CLICK.durationMs,
        )
        verifyOrder {
            mockEditionRepository.startActionEdition(expectedClick, 2)
            mockEditionRepository.upsertEditedAction()
        }
    }

    @Test
    fun `recorded gesture is added as a new action starting with its first finger`() = runTest {
        val newGesture = Gesture(id = Identifier(id = 5L), eventId = EVENT_ID, name = "Gesture", priority = 0, fingers = emptyList())
        val action = slot<Action>()
        every { mockEditionRepository.editedItemsBuilder.createNewGesture(context) } returns newGesture
        every { mockEditionRepository.editedItemsBuilder.newFingerIdentifier() } returnsMany
                listOf(Identifier(id = 100L), Identifier(id = 101L))
        every { mockEditionRepository.editedItemsBuilder.newMotionIdentifier() } returnsMany
                (200L..210L).map { Identifier(id = it) }
        every { mockEditionRepository.startActionEdition(capture(action), 0) } returns Unit
        createViewModel(emptyList())
        viewModel.startGestureCapture()

        viewModel.endGestureCapture(
            context,
            RecordedGesture.Gesture(
                fingers = listOf(
                    RecordedGestureFinger(
                        pressedAtMs = 1_000L,
                        motions = listOf(
                            RecordedGestureFingerMotion.Press(PointF(10f, 20f)),
                            RecordedGestureFingerMotion.Move(PointF(30f, 40f), moveToDurationMs = 100L),
                            RecordedGestureFingerMotion.Release,
                        ),
                    ),
                    RecordedGestureFinger(
                        pressedAtMs = 1_050L,
                        motions = listOf(
                            RecordedGestureFingerMotion.Press(PointF(50f, 60f)),
                            RecordedGestureFingerMotion.Wait(waitDurationMs = 80L),
                            RecordedGestureFingerMotion.Release,
                        ),
                    ),
                ),
            ),
        )

        assertEquals(
            newGesture.copy(
                fingers = listOf(
                    GestureFinger(
                        id = Identifier(id = 100L),
                        startTimeMs = 0L,
                        motions = listOf(
                            GestureFingerMotion.Press(Identifier(id = 200L), coordinates(10, 20), coordinates(0, 0)),
                            GestureFingerMotion.Move(Identifier(id = 201L), coordinates(30, 40), coordinates(0, 0), 100L),
                            GestureFingerMotion.Release(Identifier(id = 202L)),
                        ),
                    ),
                    GestureFinger(
                        id = Identifier(id = 101L),
                        startTimeMs = 50L,
                        motions = listOf(
                            GestureFingerMotion.Press(Identifier(id = 203L), coordinates(50, 60), coordinates(0, 0)),
                            GestureFingerMotion.Wait(Identifier(id = 204L), 80L),
                            GestureFingerMotion.Release(Identifier(id = 205L)),
                        ),
                    ),
                ),
            ),
            action.captured,
        )
        verify { mockEditionRepository.upsertEditedAction() }
    }

    @Test
    fun `recorded gesture is visualized until its action is focused`() = runTest {
        val actions = listOf(pause(id = 1))
        val newClick = click(id = 5)
        every { mockEditionRepository.editedItemsBuilder.createNewClick(context) } returns newClick
        createViewModel(actions)
        collectUiState()
        viewModel.startGestureCapture()
        viewModel.updateRecordedGesture(RECORDED_CLICK)

        viewModel.endGestureCapture(context, RECORDED_CLICK)
        val recordedVisualization = ActionBriefVisualization.Click(
            position = RECORDED_CLICK.position,
            pressDurationMs = RECORDED_CLICK.durationMs,
        )
        assertEquals(SmartActionsBriefMode.IDLE, uiState().mode)
        assertEquals(recordedVisualization, uiState().visualization)

        // The edition emits the list with the new action
        actionsStateFlow.value = actionsState(actions + newClick)
        assertEquals(1, uiState().focusedIndex)
        assertEquals(visualizationOf(newClick), uiState().visualization)

        // Once the brief has scrolled to it, the user can focus another one
        viewModel.setFocusedIndex(1)
        viewModel.setFocusedIndex(0)
        assertEquals(0, uiState().focusedIndex)
        assertEquals(visualizationOf(actions[0]), uiState().visualization)
    }

    @Test
    fun `nothing is added when no gesture is recorded`() = runTest {
        val actions = listOf(pause(id = 1))
        createViewModel(actions)
        collectUiState()
        viewModel.startGestureCapture()

        viewModel.endGestureCapture(context, null)

        verify(exactly = 0) { mockEditionRepository.upsertEditedAction() }
        assertEquals(SmartActionsBriefMode.IDLE, uiState().mode)
        assertEquals(visualizationOf(actions[0]), uiState().visualization)
    }

    @Test
    fun `cancelled capture adds nothing`() = runTest {
        val actions = listOf(pause(id = 1))
        createViewModel(actions)
        collectUiState()
        viewModel.startGestureCapture()
        viewModel.updateRecordedGesture(RECORDED_CLICK)

        viewModel.cancelGestureCapture()
        viewModel.endGestureCapture(context, RECORDED_CLICK)

        verify(exactly = 0) { mockEditionRepository.upsertEditedAction() }
        assertEquals(SmartActionsBriefMode.IDLE, uiState().mode)
        assertEquals(visualizationOf(actions[0]), uiState().visualization)
    }

    @Test
    fun `condition bitmap is loaded by the use case`() = runTest {
        val bitmap = mockk<Bitmap>()
        val condition = mockk<ScreenCondition.Image>()
        coEvery { mockGetImageConditionBitmap(condition) } returns bitmap
        createViewModel(emptyList())

        assertSame(bitmap, viewModel.getConditionBitmap(condition))
    }

    private fun createViewModel(actions: List<Action>, initialFocusedIndex: Int = 0) {
        actionsStateFlow.value = actionsState(actions)
        viewModel = SmartActionsBriefViewModel(
            destination = SmartActionsBriefDestination(initialFocusedIndex),
            editionRepository = mockEditionRepository,
            smartProcessingRepository = mockSmartProcessingRepository,
            getEditedEventActions = GetEditedEventActionsUseCase(
                mockEditionRepository,
                GetActionUiItemUseCase(context, TestAndroidApplicationsRepository()),
            ),
            getActionBriefVisualization = mockGetActionBriefVisualization,
            getImageConditionBitmap = mockGetImageConditionBitmap,
            tutorialRepository = mockTutorialRepository,
            isActionCopyAvailable = mockIsActionCopyAvailable,
            createNewActionUseCase = mockCreateNewAction,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): SmartActionsBriefUiState =
        checkNotNull(viewModel.uiState.value)

    /** A distinct visualization per action, as the real use case is tested on its own. */
    private fun visualizationOf(action: Action): ActionBriefVisualization =
        ActionBriefVisualization.Pause(durationMs = action.id.databaseId)

    private fun actionsState(
        actions: List<Action>,
        itemValidity: List<Boolean> = actions.map { true },
    ) = EditedListState(value = actions, itemValidity = itemValidity, hasChanged = false, canBeSaved = true)

    private fun pause(id: Long) = Pause(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Pause $id",
        priority = 0,
        pauseDuration = 500L,
    )

    private fun click(id: Long) = Click(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Click $id",
        priority = 0,
        pressDuration = 1L,
        position = coordinates(0, 0),
    )

    private fun coordinates(x: Int, y: Int) =
        Position.Coordinates(x = CoordinatesValue.Literal(x), y = CoordinatesValue.Literal(y))
}

private val EVENT_ID = Identifier(id = 10L)
private val RECORDED_CLICK = RecordedGesture.Click(position = PointF(120f, 340f), durationMs = 60L)
