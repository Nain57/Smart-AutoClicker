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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.changecounter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue.Condition.PositionType
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetDetectedScreenConditionsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.ConditionPositionTypeDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.CounterOperandUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.CounterOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testEvent

import io.mockk.coEvery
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
class ChangeCounterViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))
    private val editedEventStateFlow =
        MutableStateFlow(EditedElementState<Event>(screenEvent(), hasChanged = false, canBeSaved = true))
    private val editedEventScreenConditionsFlow =
        MutableStateFlow(EditedListState<ScreenCondition>(null, emptyList(), hasChanged = false, canBeSaved = true))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()

    private lateinit var context: Context
    private lateinit var getScreenConditionUiItem: GetScreenConditionUiItemUseCase
    private lateinit var viewModel: ChangeCounterViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()
        getScreenConditionUiItem = GetScreenConditionUiItemUseCase(context)

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingAction } returns flowOf(true)
        every { mockEditionState.editedActionState } returns editedActionStateFlow
        every { mockEditionState.editedEventState } returns editedEventStateFlow
        every { mockEditionState.editedEventScreenConditionsState } returns editedEventScreenConditionsFlow
        every { mockEditionState.getEditedAction<Action>() } answers { editedActionStateFlow.value.value }
        every { mockEditionState.getCounter(any()) } returns null
        every { mockEditionState.getCounter(COUNTER.counterName) } returns COUNTER
        every { mockEditionState.getCounter(OTHER_COUNTER.counterName) } returns OTHER_COUNTER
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
    fun `ui state is null when the edited action is not a change counter`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `change counter is displayed`() = runTest {
        createViewModel(changeCounter(), canBeSaved = true)
        collectUiState()

        assertEquals(
            ChangeCounterUiState(
                canBeSaved = true,
                name = ACTION_NAME,
                nameError = false,
                counter = COUNTER,
                operator = CounterOperationDropdownItem(ChangeCounter.OperationType.ADD),
                operand = CounterOperandUiItem.StaticValue(10.0),
                effectDescription = context.getString(
                    R.string.field_change_counter_effect_desc_operation,
                    COUNTER.counterName,
                    context.getString(R.string.dropdown_counter_operation_item_add),
                    "10",
                ),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `set operation effect is described`() = runTest {
        createViewModel(changeCounter(operation = ChangeCounter.OperationType.SET))
        collectUiState()

        assertEquals(
            context.getString(R.string.field_change_counter_effect_desc_set, COUNTER.counterName, "10"),
            uiState().effectDescription,
        )
    }

    @Test
    fun `null name is displayed empty and in error`() = runTest {
        createViewModel(changeCounter().copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `unknown counter is displayed without counter`() = runTest {
        createViewModel(changeCounter(counterName = "Unknown"))
        collectUiState()

        assertNull(uiState().counter)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(changeCounter())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `counter is updated`() = runTest {
        createViewModel(changeCounter())
        collectUiState()

        viewModel.setCounter(OTHER_COUNTER.counterName)

        assertEquals(OTHER_COUNTER.counterName, editedAction().counterName)
        assertEquals(OTHER_COUNTER, uiState().counter)
    }

    @Test
    fun `operation is updated`() = runTest {
        createViewModel(changeCounter())
        collectUiState()

        viewModel.setOperation(CounterOperationDropdownItem(ChangeCounter.OperationType.MINUS))

        assertEquals(ChangeCounter.OperationType.MINUS, editedAction().operation)
        assertEquals(CounterOperationDropdownItem(ChangeCounter.OperationType.MINUS), uiState().operator)
    }

    @Test
    fun `operand type change uses the default value of the new type`() = runTest {
        createViewModel(changeCounter())

        viewModel.setOperandType(CounterOperandType.COUNTER)
        assertEquals(CounterOperationValue.Counter(""), editedAction().operationValue)

        viewModel.setOperandType(CounterOperandType.CONDITION)
        assertEquals(
            CounterOperationValue.Condition(target = null, positionType = PositionType.CONDITION_CENTER_X),
            editedAction().operationValue,
        )

        viewModel.setOperandType(CounterOperandType.STATIC)
        assertEquals(CounterOperationValue.Number(0.0), editedAction().operationValue)
    }

    @Test
    fun `same operand type keeps the current value`() = runTest {
        createViewModel(changeCounter(operationValue = CounterOperationValue.Number(42.0)))

        viewModel.setOperandType(CounterOperandType.STATIC)

        assertEquals(CounterOperationValue.Number(42.0), editedAction().operationValue)
        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `static value is updated`() = runTest {
        createViewModel(changeCounter())

        viewModel.setStaticValue("12.5")

        assertEquals(CounterOperationValue.Number(12.5), editedAction().operationValue)
    }

    @Test
    fun `invalid static value is ignored`() = runTest {
        createViewModel(changeCounter())

        viewModel.setStaticValue("-")

        assertEquals(CounterOperationValue.Number(10.0), editedAction().operationValue)
    }

    @Test
    fun `operand counter is updated`() = runTest {
        createViewModel(changeCounter(operationValue = CounterOperationValue.Counter("")))
        collectUiState()

        viewModel.setOperandCounter(OTHER_COUNTER.counterName)

        assertEquals(CounterOperationValue.Counter(OTHER_COUNTER.counterName), editedAction().operationValue)
        assertEquals(CounterOperandUiItem.CounterValue(OTHER_COUNTER), uiState().operand)
    }

    @Test
    fun `operand condition is selected with the default position type`() = runTest {
        val condition = imageCondition(shouldBeDetected = true)
        setEventConditions(condition)
        createViewModel(changeCounter())
        collectUiState()

        viewModel.setOperandCondition(condition)

        assertEquals(
            CounterOperationValue.Condition(ConditionTarget.Specific(condition.id), PositionType.CONDITION_CENTER_X),
            editedAction().operationValue,
        )
        assertEquals(
            CounterOperandUiItem.ConditionValue(
                condition = getScreenConditionUiItem(condition),
                isFirstDetected = false,
                positionType = ConditionPositionTypeDropdownItem(PositionType.CONDITION_CENTER_X),
                hasAvailableConditions = true,
            ),
            uiState().operand,
        )
    }

    @Test
    fun `operand condition change keeps the position type`() = runTest {
        val condition = imageCondition(shouldBeDetected = true)
        createViewModel(
            changeCounter(operationValue = CounterOperationValue.Condition(null, PositionType.CONDITION_TOP))
        )

        viewModel.setOperandCondition(condition)

        assertEquals(
            CounterOperationValue.Condition(ConditionTarget.Specific(condition.id), PositionType.CONDITION_TOP),
            editedAction().operationValue,
        )
    }

    @Test
    fun `operand first detected condition is selected with the default position type`() = runTest {
        setEventConditions(imageCondition(shouldBeDetected = true))
        createViewModel(changeCounter(operation = ChangeCounter.OperationType.SET))
        collectUiState()

        viewModel.setOperandFirstDetectedCondition()

        assertEquals(
            CounterOperationValue.Condition(ConditionTarget.FirstDetected, PositionType.CONDITION_CENTER_X),
            editedAction().operationValue,
        )
        assertEquals(
            CounterOperandUiItem.ConditionValue(
                condition = null,
                isFirstDetected = true,
                positionType = ConditionPositionTypeDropdownItem(PositionType.CONDITION_CENTER_X),
                hasAvailableConditions = true,
            ),
            uiState().operand,
        )
        assertEquals(
            context.getString(
                R.string.field_change_counter_effect_desc_set,
                COUNTER.counterName,
                context.getString(
                    R.string.field_counter_operation_condition_value,
                    context.getString(R.string.item_condition_target_first_detected),
                    context.getString(R.string.dropdown_condition_position_type_item_center_x),
                ),
            ),
            uiState().effectDescription,
        )
    }

    @Test
    fun `operand first detected condition keeps the position type`() = runTest {
        createViewModel(
            changeCounter(operationValue = CounterOperationValue.Condition(
                ConditionTarget.Specific(CONDITION_ID),
                PositionType.CONDITION_TOP,
            ))
        )

        viewModel.setOperandFirstDetectedCondition()

        assertEquals(
            CounterOperationValue.Condition(ConditionTarget.FirstDetected, PositionType.CONDITION_TOP),
            editedAction().operationValue,
        )
    }

    @Test
    fun `operand specific condition replaces first detected`() = runTest {
        val condition = imageCondition(shouldBeDetected = true)
        createViewModel(
            changeCounter(operationValue = CounterOperationValue.Condition(
                ConditionTarget.FirstDetected,
                PositionType.CONDITION_LEFT,
            ))
        )

        viewModel.setOperandCondition(condition)

        assertEquals(
            CounterOperationValue.Condition(ConditionTarget.Specific(condition.id), PositionType.CONDITION_LEFT),
            editedAction().operationValue,
        )
    }

    @Test
    fun `operand condition position type is updated`() = runTest {
        createViewModel(
            changeCounter(operationValue = CounterOperationValue.Condition(ConditionTarget.Specific(CONDITION_ID), PositionType.CONDITION_TOP))
        )

        viewModel.setOperandConditionPositionType(ConditionPositionTypeDropdownItem(PositionType.CONDITION_LEFT))

        assertEquals(
            CounterOperationValue.Condition(ConditionTarget.Specific(CONDITION_ID), PositionType.CONDITION_LEFT),
            editedAction().operationValue,
        )
    }

    @Test
    fun `position type is ignored when the operand is not a condition`() = runTest {
        createViewModel(changeCounter())

        viewModel.setOperandConditionPositionType(ConditionPositionTypeDropdownItem(PositionType.CONDITION_LEFT))

        assertEquals(CounterOperationValue.Number(10.0), editedAction().operationValue)
    }

    @Test
    fun `only detected conditions are selectable`() = runTest {
        val detected = imageCondition(shouldBeDetected = true)
        setEventConditions(detected, imageCondition(id = 8L, shouldBeDetected = false))
        createViewModel(changeCounter())

        assertEquals(listOf(detected), viewModel.getSelectableConditions())
    }

    @Test
    fun `undetected condition operand is displayed without condition`() = runTest {
        val undetected = imageCondition(shouldBeDetected = false)
        setEventConditions(undetected)
        createViewModel(
            changeCounter(operationValue = CounterOperationValue.Condition(ConditionTarget.Specific(undetected.id), PositionType.CONDITION_TOP))
        )
        collectUiState()

        assertEquals(
            CounterOperandUiItem.ConditionValue(
                condition = null,
                isFirstDetected = false,
                positionType = ConditionPositionTypeDropdownItem(PositionType.CONDITION_TOP),
                hasAvailableConditions = false,
            ),
            uiState().operand,
        )
    }

    @Test
    fun `condition bitmap is loaded`() = runTest {
        val condition = imageCondition(shouldBeDetected = true)
        val bitmap: Bitmap = mockk()
        coEvery { mockGetImageConditionBitmap(condition) } returns bitmap
        createViewModel(changeCounter())

        assertSame(bitmap, viewModel.getConditionBitmap(condition))
    }

    @Test
    fun `change counter fields are not set on another action type`() = runTest {
        createViewModel(systemAction())

        viewModel.setCounter(OTHER_COUNTER.counterName)
        viewModel.setOperation(CounterOperationDropdownItem(ChangeCounter.OperationType.SET))
        viewModel.setOperandType(CounterOperandType.COUNTER)
        viewModel.setStaticValue("3")
        viewModel.setOperandCounter(OTHER_COUNTER.counterName)
        viewModel.setOperandCondition(imageCondition(shouldBeDetected = true))
        viewModel.setOperandFirstDetectedCondition()

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(changeCounter())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setStaticValue("3")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the action edition`() = runTest {
        createViewModel(changeCounter())

        viewModel.saveAction()
        verify { mockEditionRepository.upsertEditedAction() }

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = ChangeCounterViewModel(
            context = context,
            editionRepository = mockEditionRepository,
            editAction = EditActionUseCase(mockEditionRepository),
            counterOperand = CounterOperandUseCase(mockEditionRepository, getScreenConditionUiItem),
            getImageConditionBitmap = mockGetImageConditionBitmap,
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

    private fun uiState(): ChangeCounterUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedAction(): ChangeCounter =
        editedActionStateFlow.value.value as ChangeCounter

    private fun changeCounter(
        counterName: String = COUNTER.counterName,
        operation: ChangeCounter.OperationType = ChangeCounter.OperationType.ADD,
        operationValue: CounterOperationValue = CounterOperationValue.Number(10.0),
    ) = ChangeCounter(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        counterName = counterName,
        operation = operation,
        operationValue = operationValue,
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

    private fun screenEvent() = testEvent(
        id = EVENT_ID,
        name = "Event",
        priority = 0,
        executionFlow = EventExecutionFlow.BREAK_FRAME,
        cooldownMs = 0,
    )

}

private val SCENARIO_ID = Identifier(id = 5L)
private val EVENT_ID = Identifier(id = 2L)
private val CONDITION_ID = Identifier(id = 7L)
private const val ACTION_NAME = "Action"
private val COUNTER = Counter(counterName = "Score", defaultValue = 0.0, scenarioId = SCENARIO_ID)
private val OTHER_COUNTER = Counter(counterName = "Lives", defaultValue = 3.0, scenarioId = SCENARIO_ID)
