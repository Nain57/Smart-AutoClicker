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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario

import android.content.Context

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScenarioDialogViewModelTest {

    private val mockContext: Context = mockk()
    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk()
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: ScenarioDialogViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditionRepository.isEditingScenario } returns emptyFlow()
        every { mockEditionState.scenarioCompleteState } returns emptyFlow()
        every { mockEditionState.scenarioState } returns emptyFlow()
        every { mockEditionState.editedEventGroupsState } returns emptyFlow()

        viewModel = ScenarioDialogViewModel(mockContext, mockEditionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `start event edition starts the edition of the event`() {
        val event = mockk<Event>()

        viewModel.startEventEdition(event)

        verify(exactly = 1) { mockEditionRepository.startEventEdition(event) }
    }

    @Test
    fun `new event is created in the group and edited`() {
        val groupId = Identifier(databaseId = 4L)
        val group = mockk<EventGroup> { every { id } returns groupId }
        val event = mockk<Event>()
        every { mockEditedItemsBuilder.createNewEvent(mockContext, groupId) } returns event

        viewModel.startNewEventEdition(group)

        verify(exactly = 1) { mockEditionRepository.startEventEdition(event) }
    }
}
