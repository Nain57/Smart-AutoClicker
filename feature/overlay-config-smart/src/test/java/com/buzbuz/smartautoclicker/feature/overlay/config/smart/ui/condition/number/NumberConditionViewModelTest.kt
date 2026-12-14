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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.number

import android.content.Context
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.NumberFormatType
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditScreenConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.operation.ComparisonOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.CounterOperandUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandUiItem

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
class NumberConditionViewModelTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<ScreenCondition>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var context: Context
    private lateinit var viewModel: NumberConditionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingCondition } returns flowOf(true)
        every { mockEditionState.editedScreenConditionState } returns editedConditionStateFlow
        every { mockEditionState.getEditedCondition<ScreenCondition>() } answers { editedConditionStateFlow.value.value }
        every { mockEditionState.getCounter(any()) } returns null
        every { mockEditionState.getCounter(COUNTER.counterName) } returns COUNTER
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
    fun `ui state is null when the edited condition is not a number`() = runTest {
        createViewModel(imageCondition())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `number condition is displayed`() = runTest {
        createViewModel(numberCondition(), canBeSaved = true)
        collectUiState()

        assertEquals(
            NumberConditionUiState(
                canBeSaved = true,
                name = CONDITION_NAME,
                nameError = false,
                operator = ComparisonOperationDropdownItem(ComparisonOperation.GREATER),
                operand = CounterOperandUiItem.StaticValue(150.0),
                effectDescription = context.getString(
                    R.string.message_number_condition_static_value_desc,
                    context.getString(R.string.comparison_operator_greater_full),
                    "150",
                ),
                numberFormat = NumberFormatDropdownItem.CommaDecimal,
                shouldBeDetected = true,
                detectionAreaDescription = context.getString(R.string.generic_area_desc, 10, 20, 110, 70),
                detectionAreaError = false,
                threshold = THRESHOLD,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `condition that can't be saved is displayed`() = runTest {
        createViewModel(numberCondition(), canBeSaved = false)
        collectUiState()

        assertFalse(uiState().canBeSaved)
    }

    @Test
    fun `counter operand is displayed with its counter`() = runTest {
        createViewModel(numberCondition(counterValue = CounterOperationValue.Counter(COUNTER.counterName)))
        collectUiState()

        assertEquals(CounterOperandUiItem.CounterValue(COUNTER), uiState().operand)
        assertEquals(
            context.getString(
                R.string.message_number_condition_counter_value_desc,
                context.getString(R.string.comparison_operator_greater_full),
                COUNTER.counterName,
            ),
            uiState().effectDescription,
        )
    }

    @Test
    fun `unknown counter operand is displayed without counter`() = runTest {
        createViewModel(numberCondition(counterValue = CounterOperationValue.Counter("")))
        collectUiState()

        assertEquals(CounterOperandUiItem.CounterValue(null), uiState().operand)
    }

    @Test
    fun `empty detection area is in error`() = runTest {
        createViewModel(numberCondition(detectionArea = Rect()))
        collectUiState()

        assertTrue(uiState().detectionAreaError)
        assertEquals(context.getString(R.string.generic_detection_area_desc_empty), uiState().detectionAreaDescription)
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(numberCondition())
        collectUiState()

        viewModel.setName("")

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(numberCondition())

        viewModel.setName("New name")

        assertEquals("New name", editedCondition().name)
    }

    @Test
    fun `comparison operation is updated`() = runTest {
        createViewModel(numberCondition())

        viewModel.setComparisonOperation(ComparisonOperationDropdownItem(ComparisonOperation.LOWER_OR_EQUALS))

        assertEquals(ComparisonOperation.LOWER_OR_EQUALS, editedCondition().comparisonOperation)
    }

    @Test
    fun `counter operand type replaces the static value`() = runTest {
        createViewModel(numberCondition())

        viewModel.setOperandType(CounterOperandType.COUNTER)

        assertEquals(CounterOperationValue.Counter(""), editedCondition().counterValue)
    }

    @Test
    fun `static operand type replaces the counter`() = runTest {
        createViewModel(numberCondition(counterValue = CounterOperationValue.Counter(COUNTER.counterName)))

        viewModel.setOperandType(CounterOperandType.STATIC)

        assertEquals(CounterOperationValue.Number(0.0), editedCondition().counterValue)
    }

    @Test
    fun `same operand type keeps the operand value`() = runTest {
        createViewModel(numberCondition())

        viewModel.setOperandType(CounterOperandType.STATIC)

        assertEquals(CounterOperationValue.Number(150.0), editedCondition().counterValue)
        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `condition operand type is ignored`() = runTest {
        createViewModel(numberCondition())

        viewModel.setOperandType(CounterOperandType.CONDITION)

        assertEquals(CounterOperationValue.Number(150.0), editedCondition().counterValue)
    }

    @Test
    fun `static value is updated`() = runTest {
        createViewModel(numberCondition())

        viewModel.setStaticValue("-12.5")

        assertEquals(CounterOperationValue.Number(-12.5), editedCondition().counterValue)
    }

    @Test
    fun `static value that is not a number yet is ignored`() = runTest {
        createViewModel(numberCondition())

        viewModel.setStaticValue("-")
        viewModel.setStaticValue("")

        assertEquals(CounterOperationValue.Number(150.0), editedCondition().counterValue)
    }

    @Test
    fun `selected counter is used as operand`() = runTest {
        createViewModel(numberCondition())

        viewModel.setCounter(COUNTER.counterName)

        assertEquals(CounterOperationValue.Counter(COUNTER.counterName), editedCondition().counterValue)
    }

    @Test
    fun `number format is updated`() = runTest {
        createViewModel(numberCondition())

        viewModel.setNumberFormat(NumberFormatDropdownItem.DotDecimal)

        assertEquals(NumberFormatType.DOT_DECIMAL, editedCondition().numberFormatType)
    }

    @Test
    fun `should be detected is toggled`() = runTest {
        createViewModel(numberCondition())
        collectUiState()

        viewModel.toggleShouldBeDetected()
        assertFalse(editedCondition().shouldBeDetected)
        assertFalse(uiState().shouldBeDetected)

        viewModel.toggleShouldBeDetected()
        assertTrue(editedCondition().shouldBeDetected)
        assertTrue(uiState().shouldBeDetected)
    }

    @Test
    fun `detection area is updated`() = runTest {
        createViewModel(numberCondition())

        viewModel.setDetectionArea(Rect(1, 2, 300, 400))

        assertEquals(Rect(1, 2, 300, 400), editedCondition().detectionArea)
    }

    @Test
    fun `threshold is updated`() = runTest {
        createViewModel(numberCondition())

        viewModel.setThreshold(12)

        assertEquals(12, editedCondition().threshold)
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(numberCondition())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setThreshold(12)

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `condition referenced by actions is detected`() = runTest {
        createViewModel(numberCondition())

        every { mockEditionState.isEditedConditionReferencedByAction() } returns true
        assertTrue(viewModel.isConditionRelatedToClick())

        every { mockEditionState.isEditedConditionReferencedByAction() } returns false
        assertFalse(viewModel.isConditionRelatedToClick())
    }

    @Test
    fun `save, delete and discard end the condition edition`() = runTest {
        createViewModel(numberCondition())

        viewModel.saveCondition()
        verify { mockEditionRepository.upsertEditedCondition() }

        viewModel.deleteCondition()
        verify { mockEditionRepository.deleteEditedCondition() }

        viewModel.discardCondition()
        verify { mockEditionRepository.stopConditionEdition() }
    }

    private fun createViewModel(editedCondition: ScreenCondition?, canBeSaved: Boolean = false) {
        editedConditionStateFlow.value =
            EditedElementState(editedCondition, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = NumberConditionViewModel(
            context = context,
            editScreenCondition = EditScreenConditionUseCase(mockEditionRepository),
            counterOperand = CounterOperandUseCase(mockEditionRepository, GetScreenConditionUiItemUseCase(context)),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): NumberConditionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedCondition(): ScreenCondition.Number =
        editedConditionStateFlow.value.value as ScreenCondition.Number

    private fun numberCondition(
        counterValue: CounterOperationValue = CounterOperationValue.Number(150.0),
        detectionArea: Rect = Rect(10, 20, 110, 70),
    ) = ScreenCondition.Number(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        detectionArea = detectionArea,
        comparisonOperation = ComparisonOperation.GREATER,
        counterValue = counterValue,
        numberFormatType = NumberFormatType.COMMA_DECIMAL,
    )

    private fun imageCondition() = ScreenCondition.Image(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )
}

private val EVENT_ID = Identifier(id = 2L)
private val COUNTER = Counter(counterName = "Score", defaultValue = 0.0, scenarioId = Identifier(id = 5L))
private const val CONDITION_NAME = "Condition"
private const val THRESHOLD = 4
