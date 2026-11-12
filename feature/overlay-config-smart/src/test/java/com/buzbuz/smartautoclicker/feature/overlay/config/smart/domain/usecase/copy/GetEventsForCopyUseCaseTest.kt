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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.IRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GetEventsForCopyUseCaseTest {

    private val scenarioStateFlow =
        MutableStateFlow(EditedElementState<Scenario>(value = null, hasChanged = false, canBeSaved = false))
    private val allEditedEventsFlow = MutableStateFlow<List<Event>>(emptyList())
    private val allDbEventsFlow = MutableStateFlow<List<Event>>(emptyList())
    private val scenarioDbGroupsFlow = MutableStateFlow<List<EventGroup>>(emptyList())

    private val mockEditionState: IEditionState = mockk()
    private val mockEditionRepository: EditionRepository = mockk {
        every { editionState } returns mockEditionState
    }
    private val mockSmartRepository: IRepository = mockk()

    private lateinit var useCase: GetEventsForCopyUseCase

    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setUp() {
        every { mockEditionState.scenarioState } returns scenarioStateFlow
        every { mockEditionState.allEditedEventsFlow } returns allEditedEventsFlow
        every { mockSmartRepository.allEvents } returns allDbEventsFlow
        every { mockSmartRepository.getEventGroupsFlow(SCENARIO_ID.databaseId) } returns scenarioDbGroupsFlow
        useCase = GetEventsForCopyUseCase(
            dispatcherIo = UnconfinedTestDispatcher(),
            editionRepository = mockEditionRepository,
            smartRepository = mockSmartRepository,
        )
    }

    @Test
    fun `all empty returns empty buckets`() = runTest {
        mockScenarioId(SCENARIO_ID)

        val result = useCase().first()

        assertTrue(result.thisScenario.isEmpty())
        assertTrue(result.otherScenario.isEmpty())
    }

    @Test
    fun `complete edited events appear in thisScenario`() = runTest {
        val event = event(groupId = SCENARIO_GROUP_ID, complete = true)
        mockScenarioId(SCENARIO_ID)
        allEditedEventsFlow.value = listOf(event)

        val result = useCase().first()

        assertEquals(listOf(event), result.thisScenario)
        assertTrue(result.otherScenario.isEmpty())
    }

    @Test
    fun `incomplete edited events are excluded from thisScenario`() = runTest {
        mockScenarioId(SCENARIO_ID)
        allEditedEventsFlow.value = listOf(event(groupId = SCENARIO_GROUP_ID, complete = false))

        val result = useCase().first()

        assertTrue(result.thisScenario.isEmpty())
    }

    @Test
    fun `complete db events from other scenario appear in otherScenario`() = runTest {
        val event = event(groupId = OTHER_SCENARIO_GROUP_ID, complete = true)
        mockScenarioId(SCENARIO_ID)
        mockScenarioDbGroups(SCENARIO_GROUP_ID)
        allDbEventsFlow.value = listOf(event)

        val result = useCase().first()

        assertTrue(result.thisScenario.isEmpty())
        assertEquals(listOf(event), result.otherScenario)
    }

    @Test
    fun `complete db events from a group of the edited scenario are excluded from otherScenario`() = runTest {
        mockScenarioId(SCENARIO_ID)
        mockScenarioDbGroups(SCENARIO_GROUP_ID)
        allDbEventsFlow.value = listOf(event(groupId = SCENARIO_GROUP_ID, complete = true))

        val result = useCase().first()

        assertTrue(result.otherScenario.isEmpty())
    }

    @Test
    fun `db events are matched with the scenario groups by database id`() = runTest {
        mockScenarioId(SCENARIO_ID)
        mockScenarioDbGroups(SCENARIO_GROUP_ID)
        val groupIdWithTempId = Identifier(databaseId = SCENARIO_GROUP_ID.databaseId, tempId = 42L)
        allDbEventsFlow.value = listOf(event(groupId = groupIdWithTempId, complete = true))

        val result = useCase().first()

        assertTrue(result.otherScenario.isEmpty())
    }

    @Test
    fun `incomplete db events are excluded from otherScenario`() = runTest {
        mockScenarioId(SCENARIO_ID)
        mockScenarioDbGroups(SCENARIO_GROUP_ID)
        allDbEventsFlow.value = listOf(event(groupId = OTHER_SCENARIO_GROUP_ID, complete = false))

        val result = useCase().first()

        assertTrue(result.otherScenario.isEmpty())
    }

    @Test
    fun `all complete db events are in otherScenario when no scenario is edited`() = runTest {
        val event = event(groupId = SCENARIO_GROUP_ID, complete = true)
        allDbEventsFlow.value = listOf(event)

        val result = useCase().first()

        assertEquals(listOf(event), result.otherScenario)
    }

    // region helpers

    private fun mockScenarioId(id: Identifier) {
        val scenario = mockk<Scenario>(relaxed = true) { every { this@mockk.id } returns id }
        scenarioStateFlow.value = EditedElementState(value = scenario, hasChanged = false, canBeSaved = true)
    }

    private fun mockScenarioDbGroups(vararg groupIds: Identifier) {
        scenarioDbGroupsFlow.value = groupIds.map { groupId ->
            mockk<EventGroup>(relaxed = true) { every { id } returns groupId }
        }
    }

    private fun event(groupId: Identifier, complete: Boolean): Event =
        mockk(relaxed = true) {
            every { this@mockk.groupId } returns groupId
            every { isComplete() } returns complete
        }

    // endregion

    private companion object {
        val SCENARIO_ID = Identifier(databaseId = 1L)
        val SCENARIO_GROUP_ID = Identifier(databaseId = 10L)
        val OTHER_SCENARIO_GROUP_ID = Identifier(databaseId = 20L)
    }
}
