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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.counter

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditTriggerConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.operation.ComparisonOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.CounterOperandUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.counter.CounterReachedConditionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.counter.CounterReachedConditionViewModel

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
class CounterReachedConditionViewModelTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<TriggerCondition>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var context: Context
    private lateinit var viewModel: CounterReachedConditionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingCondition } returns flowOf(true)
        every { mockEditionState.editedTriggerConditionState } returns editedConditionStateFlow
        every { mockEditionState.getEditedCondition<TriggerCondition>() } answers { editedConditionStateFlow.value.value }
        every { mockEditionState.getCounter(any()) } returns null
        every { mockEditionState.getCounter(COUNTER.counterName) } returns COUNTER
        every { mockEditionState.getCounter(OTHER_COUNTER.counterName) } returns OTHER_COUNTER
        every { mockEditionRepository.updateEditedCondition(any()) } answers {
            editedConditionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no condition is edited`() = runTest {
        createViewModel(editedCondition = null)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null when the edited condition is not a counter one`() = runTest {
        createViewModel(timerCondition())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `counter condition is displayed`() = runTest {
        createViewModel(counterCondition(), canBeSaved = true)
        collectUiState()

        assertEquals(
            CounterReachedConditionUiState(
                canBeSaved = true,
                name = CONDITION_NAME,
                nameError = false,
                counter = COUNTER,
                operator = ComparisonOperationDropdownItem(ComparisonOperation.GREATER),
                operand = CounterOperandUiItem.StaticValue(150.0),
                effectDescription = context.getString(
                    R.string.field_change_counter_check_effect_desc,
                    COUNTER.counterName,
                    context.getString(R.string.comparison_operator_greater),
                    "150",
                ),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `unknown counter is displayed without counter`() = runTest {
        createViewModel(counterCondition(counterName = ""))
        collectUiState()

        assertNull(uiState().counter)
    }

    @Test
    fun `counter operand is displayed with its counter`() = runTest {
        createViewModel(counterCondition(counterValue = CounterOperationValue.Counter(OTHER_COUNTER.counterName)))
        collectUiState()

        assertEquals(CounterOperandUiItem.CounterValue(OTHER_COUNTER), uiState().operand)
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(counterCondition())
        collectUiState()

        viewModel.setName("")

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(counterCondition())

        viewModel.setName("New name")

        assertEquals("New name", editedCondition().name)
    }

    @Test
    fun `selected counter is checked`() = runTest {
        createViewModel(counterCondition(counterName = ""))

        viewModel.setCounter(OTHER_COUNTER.counterName)

        assertEquals(OTHER_COUNTER.counterName, editedCondition().counterName)
    }

    @Test
    fun `comparison operation is updated`() = runTest {
        createViewModel(counterCondition())

        viewModel.setComparisonOperation(ComparisonOperationDropdownItem(ComparisonOperation.LOWER_OR_EQUALS))

        assertEquals(ComparisonOperation.LOWER_OR_EQUALS, editedCondition().comparisonOperation)
    }

    @Test
    fun `counter operand type replaces the static value`() = runTest {
        createViewModel(counterCondition())

        viewModel.setOperandType(CounterOperandType.COUNTER)

        assertEquals(CounterOperationValue.Counter(""), editedCondition().counterValue)
    }

    @Test
    fun `static operand type replaces the counter`() = runTest {
        createViewModel(counterCondition(counterValue = CounterOperationValue.Counter(OTHER_COUNTER.counterName)))

        viewModel.setOperandType(CounterOperandType.STATIC)

        assertEquals(CounterOperationValue.Number(0.0), editedCondition().counterValue)
    }

    @Test
    fun `same operand type keeps the operand value`() = runTest {
        createViewModel(counterCondition())

        viewModel.setOperandType(CounterOperandType.STATIC)

        assertEquals(CounterOperationValue.Number(150.0), editedCondition().counterValue)
        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `condition operand type is ignored`() = runTest {
        createViewModel(counterCondition())

        viewModel.setOperandType(CounterOperandType.CONDITION)

        assertEquals(CounterOperationValue.Number(150.0), editedCondition().counterValue)
    }

    @Test
    fun `static value is updated`() = runTest {
        createViewModel(counterCondition())

        viewModel.setStaticValue("-12.5")

        assertEquals(CounterOperationValue.Number(-12.5), editedCondition().counterValue)
    }

    @Test
    fun `static value that is not a number yet is ignored`() = runTest {
        createViewModel(counterCondition())

        viewModel.setStaticValue("-")
        viewModel.setStaticValue("")

        assertEquals(CounterOperationValue.Number(150.0), editedCondition().counterValue)
    }

    @Test
    fun `selected operand counter is used as operand`() = runTest {
        createViewModel(counterCondition())

        viewModel.setOperandCounter(OTHER_COUNTER.counterName)

        assertEquals(CounterOperationValue.Counter(OTHER_COUNTER.counterName), editedCondition().counterValue)
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(counterCondition())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setStaticValue("12")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the condition edition`() = runTest {
        createViewModel(counterCondition())

        viewModel.saveCondition()
        verify { mockEditionRepository.upsertEditedCondition() }

        viewModel.deleteCondition()
        verify { mockEditionRepository.deleteEditedCondition() }

        viewModel.discardCondition()
        verify { mockEditionRepository.stopConditionEdition() }
    }

    private fun createViewModel(editedCondition: TriggerCondition?, canBeSaved: Boolean = false) {
        editedConditionStateFlow.value =
            EditedElementState(editedCondition, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = CounterReachedConditionViewModel(
            context = context,
            editionRepository = mockEditionRepository,
            editTriggerCondition = EditTriggerConditionUseCase(mockEditionRepository),
            counterOperand = CounterOperandUseCase(mockEditionRepository, GetScreenConditionUiItemUseCase(context)),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): CounterReachedConditionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedCondition(): TriggerCondition.OnCounterCountReached =
        editedConditionStateFlow.value.value as TriggerCondition.OnCounterCountReached

    private fun counterCondition(
        counterName: String = COUNTER.counterName,
        counterValue: CounterOperationValue = CounterOperationValue.Number(150.0),
    ) = TriggerCondition.OnCounterCountReached(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        counterName = counterName,
        comparisonOperation = ComparisonOperation.GREATER,
        counterValue = counterValue,
    )

    private fun timerCondition() = TriggerCondition.OnTimerReached(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        durationMs = 1_000,
        restartWhenReached = false,
    )
}

private val EVENT_ID = Identifier(id = 2L)
private val COUNTER = Counter(counterName = "Score", defaultValue = 0.0, scenarioId = Identifier(id = 5L))
private val OTHER_COUNTER = Counter(counterName = "Lives", defaultValue = 3.0, scenarioId = Identifier(id = 5L))
private const val CONDITION_NAME = "Condition"
