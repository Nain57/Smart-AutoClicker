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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click

import android.content.Context
import android.graphics.Point
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.actions.GESTURE_DURATION_MAX_VALUE
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfig
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditGesturePositionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetDetectedScreenConditionsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position.GesturePositionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetGesturePositionUiStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetOffsetDescriptionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getClickPressDurationConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getEventConfigPreferences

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
class ClickViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))
    private val editedEventStateFlow =
        MutableStateFlow(EditedElementState<Event>(screenEvent(), hasChanged = false, canBeSaved = true))
    private val editedEventScreenConditionsFlow =
        MutableStateFlow(EditedListState<ScreenCondition>(null, emptyList(), hasChanged = false, canBeSaved = true))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()
    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()

    private lateinit var context: Context
    private lateinit var getScreenConditionUiItem: GetScreenConditionUiItemUseCase
    private lateinit var viewModel: ClickViewModel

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
    fun `ui state is null when the edited action is not a click`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null while no event is edited`() = runTest {
        editedEventStateFlow.value = EditedElementState(null, hasChanged = false, canBeSaved = false)
        createViewModel(click())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `click is displayed`() = runTest {
        createViewModel(click(), canBeSaved = true)
        collectUiState()

        assertEquals(
            ClickUiState(
                canBeSaved = true,
                name = ACTION_NAME,
                nameError = false,
                pressDuration = "50",
                pressDurationError = false,
                position = GesturePositionUiState.Coordinates(x = "100", y = "200"),
                isConditionSelectionVisible = true,
                isOffsetVisible = true,
                offsetDescription = context.getString(R.string.field_click_offset_desc_none),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `null name and press duration are displayed empty and in error`() = runTest {
        createViewModel(click().copy(name = null, pressDuration = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
        assertEquals("", uiState().pressDuration)
        assertTrue(uiState().pressDurationError)
    }

    @Test
    fun `zero press duration is in error`() = runTest {
        createViewModel(click(pressDuration = 0L))
        collectUiState()

        assertEquals("0", uiState().pressDuration)
        assertTrue(uiState().pressDurationError)
    }

    @Test
    fun `condition selection and offset are hidden on a trigger event`() = runTest {
        editedEventStateFlow.value = EditedElementState(triggerEvent(), hasChanged = false, canBeSaved = true)
        createViewModel(click())
        collectUiState()

        assertFalse(uiState().isConditionSelectionVisible)
        assertFalse(uiState().isOffsetVisible)
    }

    @Test
    fun `offset is described with its coordinates`() = runTest {
        createViewModel(
            click().copy(
                offset = Position.Coordinates(x = CoordinatesValue.Literal(5), y = CoordinatesValue.Counter("dy")),
            )
        )
        collectUiState()

        assertEquals(context.getString(R.string.field_click_offset_desc, "5", "{dy}"), uiState().offsetDescription)
    }

    @Test
    fun `selected condition is displayed`() = runTest {
        val condition = imageCondition(shouldBeDetected = true)
        setEventConditions(condition)
        createViewModel(click(position = Position.Condition(condition.id)))
        collectUiState()

        assertEquals(
            GesturePositionUiState.OnCondition(
                condition = getScreenConditionUiItem(condition),
                isConditionSelectable = true,
                inError = false,
            ),
            uiState().position,
        )
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(click())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `press duration is updated`() = runTest {
        createViewModel(click())

        viewModel.setPressDuration("300")

        assertEquals(300L, editedAction().pressDuration)
    }

    @Test
    fun `press duration is capped to the maximum gesture duration`() = runTest {
        createViewModel(click())

        viewModel.setPressDuration("99999")

        assertEquals(GESTURE_DURATION_MAX_VALUE, editedAction().pressDuration)
    }

    @Test
    fun `empty press duration removes it`() = runTest {
        createViewModel(click())

        viewModel.setPressDuration("")

        assertNull(editedAction().pressDuration)
    }

    @Test
    fun `invalid press duration is ignored`() = runTest {
        createViewModel(click())

        viewModel.setPressDuration("abc")

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `press duration is not set on another action type`() = runTest {
        createViewModel(systemAction())

        viewModel.setPressDuration("10")

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `literal coordinates are updated`() = runTest {
        createViewModel(click())

        viewModel.setPositionX("12")
        viewModel.setPositionY("")

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(12), y = CoordinatesValue.Literal(0)),
            editedAction().position,
        )
    }

    @Test
    fun `counter coordinates are updated`() = runTest {
        createViewModel(click())

        viewModel.setPositionXCounter("x")
        viewModel.setPositionYCounter("y")

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Counter("x"), y = CoordinatesValue.Counter("y")),
            editedAction().position,
        )
    }

    @Test
    fun `literal position is provided`() = runTest {
        createViewModel(click())

        assertEquals(Point(100, 200), viewModel.getLiteralPosition())
    }

    @Test
    fun `no literal position on a counter coordinate`() = runTest {
        createViewModel(
            click(position = Position.Coordinates(x = CoordinatesValue.Literal(1), y = CoordinatesValue.Counter("y"))),
        )

        assertNull(viewModel.getLiteralPosition())
    }

    @Test
    fun `missing press duration is at 0`() = runTest {
        createViewModel(click(pressDuration = null))

        assertEquals(0L, viewModel.getPressDurationMs())
    }

    @Test
    fun `selected position replaces a condition with literal coordinates`() = runTest {
        createViewModel(click(position = Position.Condition(conditionId = CONDITION_ID)))

        viewModel.setPosition(Point(30, 40))

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(30), y = CoordinatesValue.Literal(40)),
            editedAction().position,
        )
    }

    @Test
    fun `missing offset is at 0`() = runTest {
        createViewModel(click())

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(0), y = CoordinatesValue.Literal(0)),
            viewModel.getOffset(),
        )
    }

    @Test
    fun `offset is updated`() = runTest {
        val offset = Position.Coordinates(x = CoordinatesValue.Literal(-5), y = CoordinatesValue.Counter("dy"))
        createViewModel(click())

        viewModel.setOffset(offset)

        assertEquals(offset, editedAction().offset)
        assertEquals(offset, viewModel.getOffset())
    }

    @Test
    fun `typing a coordinate on a condition click switches to coordinates`() = runTest {
        createViewModel(click(position = Position.Condition(conditionId = null)))

        viewModel.setPositionY("7")

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(0), y = CoordinatesValue.Literal(7)),
            editedAction().position,
        )
    }

    @Test
    fun `click on the detected condition`() = runTest {
        createViewModel(click())

        viewModel.setClickOnDetectedCondition()

        assertEquals(Position.Condition(conditionId = null), editedAction().position)
    }

    @Test
    fun `click on the selected condition`() = runTest {
        val condition = imageCondition(shouldBeDetected = true)
        createViewModel(click())

        viewModel.setConditionToBeClicked(condition)

        assertEquals(Position.Condition(conditionId = condition.id), editedAction().position)
    }

    @Test
    fun `removing the condition clicks on the center of the screen`() = runTest {
        createViewModel(click(position = Position.Condition(conditionId = CONDITION_ID)))

        viewModel.removeClickOnCondition()

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(540), y = CoordinatesValue.Literal(1200)),
            editedAction().position,
        )
    }

    @Test
    fun `condition must be selected with the AND operator`() = runTest {
        createViewModel(click())

        assertTrue(viewModel.shouldSelectCondition())
    }

    @Test
    fun `only detected conditions can be selected`() = runTest {
        val detected = imageCondition(id = 1L, shouldBeDetected = true)
        setEventConditions(detected, imageCondition(id = 2L, shouldBeDetected = false))
        createViewModel(click())

        assertEquals(listOf(detected), viewModel.getSelectableConditions())
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(click())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setPressDuration("42")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save keeps the press duration as default and ends the action edition`() = runTest {
        createViewModel(click(pressDuration = 750L))

        viewModel.saveAction()

        assertEquals(750L, context.getEventConfigPreferences().getClickPressDurationConfig(context))
        verify { mockEditionRepository.upsertEditedAction() }
    }

    @Test
    fun `delete and discard end the action edition`() = runTest {
        createViewModel(click())

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = ClickViewModel(
            context = context,
            editAction = EditActionUseCase(mockEditionRepository),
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

    private fun uiState(): ClickUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedAction(): Click =
        editedActionStateFlow.value.value as Click

    private fun click(
        pressDuration: Long? = 50L,
        position: Position? = Position.Coordinates(x = CoordinatesValue.Literal(100), y = CoordinatesValue.Literal(200)),
    ) = Click(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        pressDuration = pressDuration,
        position = position,
    )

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
private const val ACTION_NAME = "Action"
