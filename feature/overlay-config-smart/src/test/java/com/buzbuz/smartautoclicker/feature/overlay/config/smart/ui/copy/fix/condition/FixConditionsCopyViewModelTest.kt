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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.ItemWithMissingReferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.GetConditionMissingReferencesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingCounterReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getConditionIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetFixConditionCopyItemUseCase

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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FixConditionsCopyViewModelTest {

    /** Missing references returned for each condition, none for the conditions that are not in it. */
    private val missingReferences = mutableMapOf<Condition, List<MissingCopyReference>>()

    private val mockGetConditionMissingReferences: GetConditionMissingReferencesUseCase = mockk()
    private val mockReplaceCounter: ReplaceMissingCounterReferenceUseCase = mockk()

    private lateinit var viewModel: FixConditionsCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockGetConditionMissingReferences(any(), any()) } answers {
            val condition = firstArg<Condition>()
            ItemWithMissingReferences.ConditionItem(condition, missingReferences[condition] ?: emptyList())
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null until collected`() {
        createViewModel(timer(1L, "a"))

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `conditions are displayed in their copy order`() = runTest {
        createViewModel(timer(2L, "b"), timer(1L, "a"))
        collectUiState()

        assertEquals(listOf(fixItem(timer(2L, "b")), fixItem(timer(1L, "a"))), uiState().items)
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `conditions with missing references can't be copied`() = runTest {
        val condition = timer(1L, "a")
        missingReferences[condition] = listOf(COUNTER_REF)
        createViewModel(condition, timer(2L, "b"))
        collectUiState()

        assertEquals(listOf(fixItem(condition, listOf(COUNTER_REF)), fixItem(timer(2L, "b"))), uiState().items)
        assertFalse(uiState().items[0].isValidForCopy)
        assertTrue(uiState().items[1].isValidForCopy)
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `counter replacement fixes the condition`() = runTest {
        val condition = timer(1L, "a")
        val fixed = timer(1L, "fixed")
        missingReferences[condition] = listOf(COUNTER_REF)
        every { mockReplaceCounter(condition, COUNTER_REF, "counter") } returns fixed
        createViewModel(condition, timer(2L, "b"))
        collectUiState()

        viewModel.updateCounter(condition.id, COUNTER_REF, "counter")

        assertEquals(listOf(fixItem(fixed), fixItem(timer(2L, "b"))), uiState().items)
        assertTrue(uiState().canBeCopied)
        assertEquals(listOf(fixed, timer(2L, "b")), viewModel.getFixedConditionsToCopy())
    }

    @Test
    fun `failed counter replacement keeps the condition`() = runTest {
        val condition = timer(1L, "a")
        missingReferences[condition] = listOf(COUNTER_REF)
        every { mockReplaceCounter(condition, COUNTER_REF, "counter") } returns null
        createViewModel(condition)
        collectUiState()

        viewModel.updateCounter(condition.id, COUNTER_REF, "counter")

        assertEquals(listOf(condition), viewModel.getFixedConditionsToCopy())
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `replacement of an unknown condition is ignored`() {
        val condition = timer(1L, "a")
        createViewModel(condition)

        viewModel.updateCounter(Identifier(databaseId = 42L), COUNTER_REF, "counter")

        verify(exactly = 0) { mockReplaceCounter(any<Condition>(), any(), any()) }
        assertEquals(listOf(condition), viewModel.getFixedConditionsToCopy())
    }

    private fun createViewModel(vararg conditions: Condition) {
        viewModel = FixConditionsCopyViewModel(
            destination = FixConditionsCopyDestination(conditionsToCopy = conditions.toList(), onFixConfirmed = {}),
            getFixConditionCopyItem = GetFixConditionCopyItemUseCase(mockGetConditionMissingReferences),
            replaceMissingCounterReferenceUseCase = mockReplaceCounter,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): FixConditionsCopyUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

    private fun timer(id: Long, name: String): TriggerCondition.OnTimerReached =
        TriggerCondition.OnTimerReached(
            id = Identifier(databaseId = id),
            eventId = EVENT_ID,
            priority = 0,
            name = name,
            durationMs = 500L,
            restartWhenReached = false,
        )

    private fun fixItem(condition: Condition, missing: List<MissingCopyReference> = emptyList()): FixConditionCopyItem =
        FixConditionCopyItem(
            id = condition.id,
            icon = condition.getConditionIconRes(),
            name = condition.name,
            missingReferences = missing,
        )
}

private val EVENT_ID = Identifier(databaseId = 10L)
private val COUNTER_REF = MissingCopyReference.CounterReference(name = "counter")
