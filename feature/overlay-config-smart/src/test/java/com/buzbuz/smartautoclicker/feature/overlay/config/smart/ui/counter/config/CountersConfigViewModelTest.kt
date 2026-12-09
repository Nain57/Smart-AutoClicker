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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.config

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.GetCounterReadReferencesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.GetCounterWriteReferencesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.GetReferencedCountersUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.ReplaceCounterUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterReference

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class CountersConfigViewModelTest {

    private val countersFlow = MutableStateFlow<List<Counter>>(emptyList())
    private val readReferencesFlow = MutableStateFlow<Map<String, Set<CounterReference>>>(emptyMap())
    private val writeReferencesFlow = MutableStateFlow<Map<String, Set<CounterReference>>>(emptyMap())

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockGetReadReferences: GetCounterReadReferencesUseCase = mockk()
    private val mockGetWriteReferences: GetCounterWriteReferencesUseCase = mockk()
    private val mockReplaceCounter: ReplaceCounterUseCase = mockk(relaxed = true)

    private lateinit var context: Context
    private lateinit var viewModel: CountersConfigViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.allEditedCountersFlow } returns countersFlow
        every { mockGetReadReferences() } returns readReferencesFlow
        every { mockGetWriteReferences() } returns writeReferencesFlow

        viewModel = CountersConfigViewModel(
            context = context,
            getReferencedCountersUseCase = GetReferencedCountersUseCase(
                editionRepository = mockEditionRepository,
                getCounterReadReferencesUseCase = mockGetReadReferences,
                getCounterWriteReferencesUseCase = mockGetWriteReferences,
            ),
            replaceCounterUseCase = mockReplaceCounter,
            editionRepository = mockEditionRepository,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `counters are sorted by name`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter("score"), counter("lives"), counter("bonus"))

        assertEquals(listOf("bonus", "lives", "score"), uiState().counters.map { it.name })
    }

    @Test
    fun `unreferenced counter can be deleted directly`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A))

        val item = uiState().counters.single()
        assertFalse(item.isReferenced)
        assertFalse(item.writtenByEnabled)
        assertFalse(item.readByEnabled)
        assertTrue(item.deleteEnabled)
        assertEquals(context.getString(R.string.button_text_counter_delete), item.deleteText)
    }

    @Test
    fun `referenced counter displays its references count`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A), counter(COUNTER_B))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))
        writeReferencesFlow.value = mapOf(COUNTER_A to references(2))

        val item = uiState().counters.first { it.name == COUNTER_A }
        assertTrue(item.isReferenced)
        assertTrue(item.writtenByEnabled)
        assertTrue(item.readByEnabled)
        assertTrue(item.deleteEnabled)
        val resources = context.resources
        assertEquals(resources.getQuantityString(R.plurals.button_text_counter_actions_references, 2, 2), item.writtenByText)
        assertEquals(resources.getQuantityString(R.plurals.button_text_counter_conditions_references, 1, 1), item.readByText)
        assertEquals(context.getString(R.string.button_text_counter_delete_and_replace), item.deleteText)
    }

    @Test
    fun `referenced counter can't be deleted when it is the only one`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))

        assertFalse(uiState().counters.single().deleteEnabled)
    }

    @Test
    fun `counter click expands it`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A))

        viewModel.onCounterClicked(COUNTER_A)
        assertTrue(uiState().counters.single().isExpanded)

        viewModel.onCounterClicked(COUNTER_A)
        assertTrue(uiState().counters.single().isExpanded)
    }

    @Test
    fun `expand collapse click toggles the counter`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A))

        viewModel.onExpandCollapseClicked(COUNTER_A)
        assertTrue(uiState().counters.single().isExpanded)

        viewModel.onExpandCollapseClicked(COUNTER_A)
        assertFalse(uiState().counters.single().isExpanded)
    }

    @Test
    fun `starting value is updated`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A, defaultValue = 0.0))

        viewModel.setStartingValue(COUNTER_A, "4.5")

        verify { mockEditionRepository.updateCounter(counter(COUNTER_A, defaultValue = 4.5)) }
    }

    @Test
    fun `invalid or unchanged starting value is ignored`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A, defaultValue = 2.0))

        viewModel.setStartingValue(COUNTER_A, "")
        viewModel.setStartingValue(COUNTER_A, "abc")
        viewModel.setStartingValue(COUNTER_A, "2")

        verify(exactly = 0) { mockEditionRepository.updateCounter(any()) }
    }

    @Test
    fun `unreferenced counter is deleted`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A))

        viewModel.deleteCounter(COUNTER_A)

        verify { mockEditionRepository.deleteCounter(counter(COUNTER_A)) }
    }

    @Test
    fun `referenced counter is not deleted directly`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A), counter(COUNTER_B))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))

        viewModel.deleteCounter(COUNTER_A)

        verify(exactly = 0) { mockEditionRepository.deleteCounter(any()) }
    }

    @Test
    fun `referenced counter is selected for replacement`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A), counter(COUNTER_B))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))
        viewModel.onExpandCollapseClicked(COUNTER_B)

        viewModel.selectForReplacement(COUNTER_A)

        val state = uiState()
        assertTrue(state.isReplacing)
        assertTrue(viewModel.isReplacing())
        val (itemA, itemB) = state.counters
        assertTrue(itemA.isSelectedForReplacement)
        assertTrue(itemA.isExpanded)
        assertFalse(itemB.isSelectedForReplacement)
        assertFalse(itemB.isExpanded)
    }

    @Test
    fun `unreferenced counter is not selected for replacement`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A), counter(COUNTER_B))

        viewModel.selectForReplacement(COUNTER_A)

        assertFalse(uiState().isReplacing)
    }

    @Test
    fun `only counter is not selected for replacement`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))

        viewModel.selectForReplacement(COUNTER_A)

        assertFalse(uiState().isReplacing)
    }

    @Test
    fun `counter click while replacing replaces and deletes the selected counter`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A), counter(COUNTER_B))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))
        viewModel.selectForReplacement(COUNTER_A)

        viewModel.onCounterClicked(COUNTER_B)

        verifyOrder {
            mockReplaceCounter(from = counter(COUNTER_A), to = counter(COUNTER_B))
            mockEditionRepository.deleteCounter(counter(COUNTER_A))
        }
        assertFalse(uiState().isReplacing)
    }

    @Test
    fun `expand collapse click while replacing replaces and deletes the selected counter`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A), counter(COUNTER_B))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))
        viewModel.selectForReplacement(COUNTER_A)

        viewModel.onExpandCollapseClicked(COUNTER_B)

        verify { mockReplaceCounter(from = counter(COUNTER_A), to = counter(COUNTER_B)) }
        verify { mockEditionRepository.deleteCounter(counter(COUNTER_A)) }
        assertFalse(uiState().isReplacing)
    }

    @Test
    fun `clicking the replaced counter does not replace it by itself`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A), counter(COUNTER_B))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))
        viewModel.selectForReplacement(COUNTER_A)

        viewModel.onCounterClicked(COUNTER_A)

        verify(exactly = 0) { mockReplaceCounter(any(), any()) }
        verify(exactly = 0) { mockEditionRepository.deleteCounter(any()) }
        assertTrue(uiState().isReplacing)
    }

    @Test
    fun `cancel replacement keeps the counter`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A), counter(COUNTER_B))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))
        viewModel.selectForReplacement(COUNTER_A)

        viewModel.cancelReplacement()
        viewModel.onCounterClicked(COUNTER_B)

        verify(exactly = 0) { mockReplaceCounter(any(), any()) }
        verify(exactly = 0) { mockEditionRepository.deleteCounter(any()) }
        assertFalse(uiState().isReplacing)
        assertTrue(uiState().counters.first { it.name == COUNTER_B }.isExpanded)
    }

    @Test
    fun `edition is ignored while replacing`() = runTest {
        collectUiState()
        countersFlow.value = listOf(counter(COUNTER_A), counter(COUNTER_B))
        readReferencesFlow.value = mapOf(COUNTER_A to references(1))
        viewModel.selectForReplacement(COUNTER_A)

        viewModel.setStartingValue(COUNTER_B, "10")
        viewModel.deleteCounter(COUNTER_B)

        verify(exactly = 0) { mockEditionRepository.updateCounter(any()) }
        verify(exactly = 0) { mockEditionRepository.deleteCounter(any()) }
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): CountersConfigUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

    private fun counter(name: String, defaultValue: Double = 0.0): Counter =
        Counter(counterName = name, defaultValue = defaultValue, scenarioId = SCENARIO_ID)

    private fun references(count: Int): Set<CounterReference> =
        List(count) { mockk<CounterReference>() }.toSet()

    private companion object {
        val SCENARIO_ID = Identifier(databaseId = 1L)
        const val COUNTER_A = "counterA"
        const val COUNTER_B = "counterB"
    }
}
