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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture

import android.content.Context
import android.graphics.Point
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfig
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion.Release.Hold
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditGesturePositionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditGestureUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetDetectedScreenConditionsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position.GesturePositionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetGesturePositionUiStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetOffsetDescriptionUseCase

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GestureViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))
    private val editedEventStateFlow =
        MutableStateFlow(EditedElementState<Event>(screenEvent(), hasChanged = false, canBeSaved = true))
    private val editedEventScreenConditionsFlow =
        MutableStateFlow(EditedListState<ScreenCondition>(null, emptyList(), hasChanged = false, canBeSaved = true))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk()
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()
    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()

    private lateinit var context: Context
    private lateinit var getScreenConditionUiItem: GetScreenConditionUiItemUseCase
    private lateinit var viewModel: GestureViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()
        getScreenConditionUiItem = GetScreenConditionUiItemUseCase(context)

        every { mockDisplayConfigManager.displayConfig } returns DisplayConfig(
            sizePx = Point(1080, 2400),
            orientation = 0,
            safeInsetTopPx = 0,
            roundedCorners = emptyMap(),
        )
        every { mockEditedItemsBuilder.createNewGestureFinger() } returns finger(id = NEW_ID)
        every { mockEditedItemsBuilder.createNewGestureMotionMove() } returns move(id = NEW_ID)
        every { mockEditedItemsBuilder.createNewGestureMotionWait() } returns wait(id = NEW_ID)
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingAction } returns flowOf(true)
        every { mockEditionState.editedActionState } returns editedActionStateFlow
        every { mockEditionState.editedEventState } returns editedEventStateFlow
        every { mockEditionState.editedEventScreenConditionsState } returns editedEventScreenConditionsFlow
        every { mockEditionState.getEditedEvent() } answers { editedEventStateFlow.value.value }
        every { mockEditionState.getEditedAction<Action>() } answers { editedActionStateFlow.value.value }
        every { mockEditionRepository.updateEditedAction(any()) } answers {
            editedActionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no action is edited`() = runTest {
        createViewModel(editedAction = null)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null when the edited action is not a gesture`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null while no event is edited`() = runTest {
        editedEventStateFlow.value = EditedElementState(null, hasChanged = false, canBeSaved = false)
        createViewModel(gesture(finger(id = 1L)))
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `gesture is displayed`() = runTest {
        createViewModel(gesture(finger(id = 1L)), canBeSaved = true)
        collectUiState()

        assertEquals(
            GestureUiState(
                canBeSaved = true,
                name = ACTION_NAME,
                nameError = false,
                finger = GestureFingerUiState(
                    count = 1,
                    selectedIndex = 0,
                    indexesInError = emptySet(),
                    startTimeMs = "0",
                    isStartTimeEditable = false,
                    isDeletable = false,
                    durationDescription = context.getString(
                        R.string.item_header_finger_desc,
                        1L,
                        Gesture.GESTURE_MAXIMUM_DURATION_MS,
                    ),
                    durationError = false,
                ),
                motions = listOf(
                    GestureMotionUiState.Press(
                        id = Identifier(id = PRESS_ID),
                        isExpanded = false,
                        description = context.getString(R.string.item_desc_gesture_press_value, "100", "200"),
                        isInError = false,
                        position = GesturePositionUiState.Coordinates(x = "100", y = "200"),
                        isConditionSelectionVisible = true,
                        offsetDescription = context.getString(R.string.field_click_offset_desc, "0", "0"),
                    ),
                    GestureMotionUiState.Release(
                        id = Identifier(id = RELEASE_ID),
                        isExpanded = false,
                        description = context.getString(R.string.item_desc_gesture_release_now),
                        isInError = false,
                        isExpandable = true,
                        releaseWhen = ReleaseWhenItem.Now,
                        releaseWhenDescription = context.getString(R.string.field_gesture_release_desc_now),
                        holdDurationMs = null,
                        holdDurationError = false,
                    ),
                ),
                isAddWaitVisible = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `null name is displayed empty and in error`() = runTest {
        createViewModel(gesture(finger(id = 1L)).copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `other fingers have an editable start time and can be deleted`() = runTest {
        createViewModel(gesture(finger(id = 1L), finger(id = 2L, startTimeMs = 300L)))
        collectUiState()

        viewModel.selectFinger(1)

        assertEquals(1, uiState().finger.selectedIndex)
        assertEquals("300", uiState().finger.startTimeMs)
        assertTrue(uiState().finger.isStartTimeEditable)
        assertTrue(uiState().finger.isDeletable)
    }

    @Test
    fun `finger selection is kept in the gesture fingers`() = runTest {
        createViewModel(gesture(finger(id = 1L), finger(id = 2L)))
        collectUiState()

        viewModel.selectFinger(7)

        assertEquals(1, uiState().finger.selectedIndex)
    }

    @Test
    fun `incomplete fingers and too long fingers are in error`() = runTest {
        val tooLong = finger(id = 2L, startTimeMs = Gesture.GESTURE_MAXIMUM_DURATION_MS)
        createViewModel(gesture(finger(id = 1L, move(id = 10L, durationMs = 0L)), tooLong))
        collectUiState()

        assertEquals(setOf(0, 1), uiState().finger.indexesInError)

        viewModel.selectFinger(1)
        assertTrue(uiState().finger.durationError)
    }

    @Test
    fun `added finger is selected`() = runTest {
        createViewModel(gesture(finger(id = 1L)))
        collectUiState()

        viewModel.addFinger()

        assertEquals(2, editedGesture().fingers.size)
        assertEquals(1, uiState().finger.selectedIndex)
    }

    @Test
    fun `deleting a finger selects the previous one`() = runTest {
        createViewModel(gesture(finger(id = 1L), finger(id = 2L), finger(id = 3L)))
        collectUiState()
        viewModel.selectFinger(2)

        viewModel.deleteFinger()

        assertEquals(listOf(1L, 2L), editedGesture().fingers.map { it.id.databaseId })
        assertEquals(1, uiState().finger.selectedIndex)
    }

    @Test
    fun `first finger can't be deleted`() = runTest {
        createViewModel(gesture(finger(id = 1L), finger(id = 2L)))

        viewModel.deleteFinger()

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `start time of the selected finger is updated`() = runTest {
        createViewModel(gesture(finger(id = 1L), finger(id = 2L)))
        viewModel.selectFinger(1)

        viewModel.setFingerStartTime("150")
        assertEquals(150L, editedGesture().fingers[1].startTimeMs)

        viewModel.setFingerStartTime("")
        assertEquals(0L, editedGesture().fingers[1].startTimeMs)
    }

    @Test
    fun `start time of the first finger and invalid start times are ignored`() = runTest {
        createViewModel(gesture(finger(id = 1L), finger(id = 2L)))

        viewModel.setFingerStartTime("150")
        viewModel.selectFinger(1)
        viewModel.setFingerStartTime("abc")

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `added move is inserted before the release and expanded`() = runTest {
        createViewModel(gesture(finger(id = 1L)))
        collectUiState()

        viewModel.addMove()

        assertEquals(listOf(PRESS_ID, NEW_ID, RELEASE_ID), motionIds())
        assertTrue(uiState().motions[1].isExpanded)
    }

    @Test
    fun `added wait is inserted before the release and expanded`() = runTest {
        createViewModel(gesture(finger(id = 1L)))
        collectUiState()

        viewModel.addWait()

        assertEquals(listOf(PRESS_ID, NEW_ID, RELEASE_ID), motionIds())
        assertTrue(uiState().motions[1] is GestureMotionUiState.Wait)
        assertTrue(uiState().motions[1].isExpanded)
    }

    @Test
    fun `motion is expanded and collapsed`() = runTest {
        createViewModel(gesture(finger(id = 1L)))
        collectUiState()

        viewModel.toggleMotionExpanded(Identifier(id = PRESS_ID))
        assertTrue(uiState().motions[0].isExpanded)

        viewModel.toggleMotionExpanded(Identifier(id = PRESS_ID))
        assertFalse(uiState().motions[0].isExpanded)
    }

    @Test
    fun `intermediate motions can only move between the press and the release`() = runTest {
        createViewModel(gesture(finger(id = 1L, move(id = 10L), wait(id = 11L))))
        collectUiState()

        val move = uiState().motions[1] as GestureMotionUiState.Move
        val wait = uiState().motions[2] as GestureMotionUiState.Wait
        assertFalse(move.canMoveUp)
        assertTrue(move.canMoveDown)
        assertTrue(wait.canMoveUp)
        assertFalse(wait.canMoveDown)
    }

    @Test
    fun `motions are reordered`() = runTest {
        createViewModel(gesture(finger(id = 1L, move(id = 10L), wait(id = 11L))))

        viewModel.moveMotionDown(Identifier(id = 10L))
        assertEquals(listOf(PRESS_ID, 11L, 10L, RELEASE_ID), motionIds())

        viewModel.moveMotionUp(Identifier(id = 10L))
        assertEquals(listOf(PRESS_ID, 10L, 11L, RELEASE_ID), motionIds())
    }

    @Test
    fun `motion is deleted`() = runTest {
        createViewModel(gesture(finger(id = 1L, move(id = 10L))))

        viewModel.deleteMotion(Identifier(id = 10L))

        assertEquals(listOf(PRESS_ID, RELEASE_ID), motionIds())
    }

    @Test
    fun `motion duration is updated`() = runTest {
        createViewModel(gesture(finger(id = 1L, move(id = 10L), wait(id = 11L))))

        viewModel.setMotionDuration(Identifier(id = 10L), "400")
        viewModel.setMotionDuration(Identifier(id = 11L), "")

        assertEquals(400L, (editedGesture().fingers[0].motions[1] as GestureFingerMotion.Move).durationMs)
        assertEquals(0L, (editedGesture().fingers[0].motions[2] as GestureFingerMotion.Wait).durationMs)
    }

    @Test
    fun `invalid motion duration is ignored`() = runTest {
        createViewModel(gesture(finger(id = 1L, move(id = 10L))))

        viewModel.setMotionDuration(Identifier(id = 10L), "abc")

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `invalid motion duration is in error`() = runTest {
        createViewModel(gesture(finger(id = 1L, move(id = 10L, durationMs = 0L))))
        collectUiState()

        val move = uiState().motions[1] as GestureMotionUiState.Move
        assertTrue(move.durationError)
        assertTrue(move.isInError)
    }

    @Test
    fun `release for a duration is displayed`() = runTest {
        createViewModel(gesture(finger(id = 1L, hold = Hold.ForDuration(500L))))
        collectUiState()

        val release = uiState().motions.last() as GestureMotionUiState.Release
        assertEquals(ReleaseWhenItem.ForDuration, release.releaseWhen)
        assertEquals("500", release.holdDurationMs)
        assertFalse(release.holdDurationError)
        assertEquals(context.getString(R.string.item_desc_gesture_release_for_duration, 500L), release.description)
    }

    @Test
    fun `release of other fingers can't hold`() = runTest {
        createViewModel(gesture(finger(id = 1L), finger(id = 2L, hold = Hold.UntilActionsEnd)))
        collectUiState()

        viewModel.selectFinger(1)
        viewModel.toggleMotionExpanded(Identifier(id = RELEASE_ID))

        val release = uiState().motions.last() as GestureMotionUiState.Release
        assertFalse(release.isExpandable)
        assertFalse(release.isExpanded)
        assertEquals(ReleaseWhenItem.Now, release.releaseWhen)
    }

    @Test
    fun `release after a duration holds for one second by default`() = runTest {
        createViewModel(gesture(finger(id = 1L)))

        viewModel.setReleaseWhen(Identifier(id = RELEASE_ID), ReleaseWhenItem.ForDuration)

        assertEquals(Hold.ForDuration(1000L), editedRelease().hold)
    }

    @Test
    fun `release when is updated`() = runTest {
        createViewModel(gesture(finger(id = 1L)))

        viewModel.setReleaseWhen(Identifier(id = RELEASE_ID), ReleaseWhenItem.OnceUnfulfilled)
        assertEquals(Hold.UntilUnfulfilled, editedRelease().hold)

        viewModel.setReleaseWhen(Identifier(id = RELEASE_ID), ReleaseWhenItem.UntilActionsEnd)
        assertEquals(Hold.UntilActionsEnd, editedRelease().hold)

        viewModel.setReleaseWhen(Identifier(id = RELEASE_ID), ReleaseWhenItem.Now)
        assertEquals(Hold.None, editedRelease().hold)
    }

    @Test
    fun `hold duration is updated`() = runTest {
        createViewModel(gesture(finger(id = 1L, hold = Hold.ForDuration(500L))))

        viewModel.setReleaseHoldDuration(Identifier(id = RELEASE_ID), "2500")

        assertEquals(Hold.ForDuration(2500L), editedRelease().hold)
    }

    @Test
    fun `release of other fingers is not updated`() = runTest {
        createViewModel(gesture(finger(id = 1L), finger(id = 2L)))
        viewModel.selectFinger(1)

        viewModel.setReleaseWhen(Identifier(id = RELEASE_ID), ReleaseWhenItem.UntilActionsEnd)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `position selected on the screen replaces the condition with literal coordinates`() = runTest {
        createViewModel(gesture(finger(id = 1L, position = Position.Condition(CONDITION_ID))))

        viewModel.setMotionPosition(Identifier(id = PRESS_ID), Point(15, 25))

        assertEquals(coordinates(15, 25), editedPosition(0))
    }

    @Test
    fun `gesture edited on the screen replaces the edited one`() = runTest {
        createViewModel(gesture(finger(id = 1L)))
        val editedOnScreen = gesture(finger(id = 1L, move(id = 10L)))

        viewModel.setEditedGesture(editedOnScreen)

        assertEquals(editedOnScreen, viewModel.getEditedGesture())
        assertEquals(editedOnScreen, editedGesture())
    }

    @Test
    fun `selected finger index is kept in the gesture fingers`() = runTest {
        createViewModel(gesture(finger(id = 1L), finger(id = 2L)))

        assertEquals(0, viewModel.getSelectedFingerIndex())
        viewModel.selectFinger(1)
        assertEquals(1, viewModel.getSelectedFingerIndex())
        viewModel.selectFinger(5)
        assertEquals(1, viewModel.getSelectedFingerIndex())
    }

    @Test
    fun `literal and counter coordinates are updated`() = runTest {
        createViewModel(gesture(finger(id = 1L, move(id = 10L))))

        viewModel.setMotionX(Identifier(id = PRESS_ID), "12")
        viewModel.setMotionYCounter(Identifier(id = PRESS_ID), "y")
        viewModel.setMotionXCounter(Identifier(id = 10L), "x")
        viewModel.setMotionY(Identifier(id = 10L), "")

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(12), y = CoordinatesValue.Counter("y")),
            editedPosition(0),
        )
        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Counter("x"), y = CoordinatesValue.Literal(0)),
            editedPosition(1),
        )
    }

    @Test
    fun `motion offset is updated`() = runTest {
        val offset = Position.Coordinates(x = CoordinatesValue.Literal(-5), y = CoordinatesValue.Counter("dy"))
        createViewModel(gesture(finger(id = 1L, move(id = 10L))))

        viewModel.setMotionOffset(Identifier(id = 10L), offset)

        assertEquals(coordinates(0, 0), viewModel.getMotionOffset(Identifier(id = PRESS_ID)))
        assertEquals(offset, viewModel.getMotionOffset(Identifier(id = 10L)))
        assertEquals(offset, (editedGesture().fingers.first().motions[1] as GestureFingerMotion.Move).offset)
    }

    @Test
    fun `offset of a motion without position is at 0 and not updated`() = runTest {
        createViewModel(gesture(finger(id = 1L, wait(id = 10L))))

        viewModel.setMotionOffset(Identifier(id = 10L), coordinates(5, 5))

        assertEquals(coordinates(0, 0), viewModel.getMotionOffset(Identifier(id = 10L)))
        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `motion on conditions`() = runTest {
        val condition = imageCondition(shouldBeDetected = true)
        createViewModel(gesture(finger(id = 1L)))

        viewModel.setMotionOnDetectedCondition(Identifier(id = PRESS_ID))
        assertEquals(Position.Condition(conditionId = null), editedPosition(0))

        viewModel.setMotionCondition(Identifier(id = PRESS_ID), condition)
        assertEquals(Position.Condition(conditionId = condition.id), editedPosition(0))

        viewModel.removeMotionCondition(Identifier(id = PRESS_ID))
        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(540), y = CoordinatesValue.Literal(1200)),
            editedPosition(0),
        )
    }

    @Test
    fun `selected condition is displayed`() = runTest {
        val condition = imageCondition(shouldBeDetected = true)
        setEventConditions(condition)
        createViewModel(gesture(finger(id = 1L, position = Position.Condition(condition.id))))
        collectUiState()

        val press = uiState().motions.first() as GestureMotionUiState.Press
        assertEquals(
            GesturePositionUiState.OnCondition(
                condition = getScreenConditionUiItem(condition),
                isConditionSelectable = true,
                inError = false,
            ),
            press.position,
        )
        assertEquals(context.getString(R.string.item_desc_gesture_press_condition, condition.name), press.description)
        assertFalse(press.isInError)
    }

    @Test
    fun `motion on a missing condition is in error`() = runTest {
        createViewModel(gesture(finger(id = 1L, move(id = 10L, position = Position.Condition(CONDITION_ID)))))
        collectUiState()

        val move = uiState().motions[1] as GestureMotionUiState.Move
        assertTrue(move.isInError)
        assertEquals(context.getString(R.string.item_desc_gesture_move_condition_error), move.description)
    }

    @Test
    fun `condition selection is hidden on a trigger event`() = runTest {
        editedEventStateFlow.value = EditedElementState(triggerEvent(), hasChanged = false, canBeSaved = true)
        createViewModel(gesture(finger(id = 1L)))
        collectUiState()

        assertFalse((uiState().motions.first() as GestureMotionUiState.Press).isConditionSelectionVisible)
    }

    @Test
    fun `condition must be selected with the AND operator`() = runTest {
        createViewModel(gesture(finger(id = 1L)))

        assertTrue(viewModel.shouldSelectCondition())
    }

    @Test
    fun `only detected conditions can be selected`() = runTest {
        val detected = imageCondition(id = 1L, shouldBeDetected = true)
        setEventConditions(detected, imageCondition(id = 2L, shouldBeDetected = false))
        createViewModel(gesture(finger(id = 1L)))

        assertEquals(listOf(detected), viewModel.getSelectableConditions())
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(gesture(finger(id = 1L)))

        viewModel.setName("New name")

        assertEquals("New name", editedGesture().name)
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(gesture(finger(id = 1L)))
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.addMove()

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the action edition`() = runTest {
        createViewModel(gesture(finger(id = 1L)))

        viewModel.saveAction()
        verify { mockEditionRepository.upsertEditedAction() }

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = GestureViewModel(
            context = context,
            editAction = EditActionUseCase(mockEditionRepository),
            editGesture = EditGestureUseCase(mockEditionRepository),
            editGesturePosition = EditGesturePositionUseCase(mockEditionRepository, mockDisplayConfigManager),
            getGesturePositionUiState = GetGesturePositionUiStateUseCase(getScreenConditionUiItem),
            getOffsetDescription = GetOffsetDescriptionUseCase(context),
            getImageConditionBitmap = mockGetImageConditionBitmap,
            editionRepository = mockEditionRepository,
            getDetectedScreenConditions = GetDetectedScreenConditionsUseCase(mockEditionRepository),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun setEventConditions(vararg conditions: ScreenCondition) {
        editedEventScreenConditionsFlow.value = EditedListState(
            value = conditions.toList(),
            itemValidity = conditions.map { true },
            hasChanged = false,
            canBeSaved = true,
        )
    }

    private fun uiState(): GestureUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedGesture(): Gesture =
        editedActionStateFlow.value.value as Gesture

    private fun motionIds(): List<Long> =
        editedGesture().fingers.first().motions.map { it.id.databaseId }

    private fun editedRelease(): GestureFingerMotion.Release =
        editedGesture().fingers.first().motions.last() as GestureFingerMotion.Release

    private fun editedPosition(motionIndex: Int): Position =
        when (val motion = editedGesture().fingers.first().motions[motionIndex]) {
            is GestureFingerMotion.Press -> motion.position
            is GestureFingerMotion.Move -> motion.position
            else -> throw IllegalArgumentException("Motion has no position")
        }

    private fun gesture(vararg fingers: GestureFinger) = Gesture(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        fingers = fingers.toList(),
    )

    private fun finger(
        id: Long,
        vararg motions: GestureFingerMotion,
        startTimeMs: Long = 0L,
        position: Position = coordinates(100, 200),
        hold: Hold = Hold.None,
    ) = GestureFinger(
        id = Identifier(id = id),
        startTimeMs = startTimeMs,
        motions = listOf(
            GestureFingerMotion.Press(id = Identifier(id = PRESS_ID), position = position, offset = coordinates(0, 0)),
        ) + motions + GestureFingerMotion.Release(id = Identifier(id = RELEASE_ID), hold = hold),
    )

    private fun move(id: Long, durationMs: Long = 200L, position: Position = coordinates(300, 400)) =
        GestureFingerMotion.Move(
            id = Identifier(id = id),
            position = position,
            offset = coordinates(0, 0),
            durationMs = durationMs,
        )

    private fun wait(id: Long) = GestureFingerMotion.Wait(id = Identifier(id = id), durationMs = 200L)

    private fun coordinates(x: Int, y: Int) =
        Position.Coordinates(x = CoordinatesValue.Literal(x), y = CoordinatesValue.Literal(y))

    private fun systemAction() = SystemAction(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        type = SystemAction.Type.BACK,
    )

    private fun imageCondition(id: Long = CONDITION_ID.databaseId, shouldBeDetected: Boolean) = ScreenCondition.Image(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Condition $id",
        threshold = 4,
        shouldBeDetected = shouldBeDetected,
        priority = 0,
        path = "/path",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )

    private fun screenEvent() = ScreenEvent(
        id = EVENT_ID,
        scenarioId = SCENARIO_ID,
        name = "Event",
        conditionOperator = AND,
        priority = 0,
        keepDetecting = false,
        cooldownMs = 0,
    )

    private fun triggerEvent() = TriggerEvent(
        id = EVENT_ID,
        scenarioId = SCENARIO_ID,
        name = "Event",
        conditionOperator = AND,
    )
}

private val SCENARIO_ID = Identifier(id = 5L)
private val EVENT_ID = Identifier(id = 2L)
private val CONDITION_ID = Identifier(id = 7L)
private const val PRESS_ID = 100L
private const val RELEASE_ID = 101L
private const val NEW_ID = 200L
private const val ACTION_NAME = "Action"
