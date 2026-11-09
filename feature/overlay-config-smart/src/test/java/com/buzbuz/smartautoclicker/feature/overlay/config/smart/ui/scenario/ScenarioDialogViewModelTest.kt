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

import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
        every { mockEditionState.editedScreenEventsState } returns emptyFlow()
        every { mockEditionState.editedTriggerEventsState } returns emptyFlow()

        viewModel = ScenarioDialogViewModel(mockContext, mockEditionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `start event edition starts the edition of the event`() {
        val event = mockk<ScreenEvent>()

        viewModel.startEventEdition(event)

        verify(exactly = 1) { mockEditionRepository.startEventEdition(event) }
    }

    @Test
    fun `new event on the image events page is a screen event`() {
        val event = mockk<ScreenEvent>()
        every { mockEditedItemsBuilder.createNewImageEvent(mockContext) } returns event

        assertTrue(viewModel.startNewEventEdition(ScenarioPage.IMAGE_EVENTS))
        verify(exactly = 1) { mockEditionRepository.startEventEdition(event) }
    }

    @Test
    fun `new event on the trigger events page is a trigger event`() {
        val event = mockk<TriggerEvent>()
        every { mockEditedItemsBuilder.createNewTriggerEvent(mockContext) } returns event

        assertTrue(viewModel.startNewEventEdition(ScenarioPage.TRIGGER_EVENTS))
        verify(exactly = 1) { mockEditionRepository.startEventEdition(event) }
    }

    @Test
    fun `no event edition is started from the other pages`() {
        assertFalse(viewModel.startNewEventEdition(ScenarioPage.CONFIG))
        assertFalse(viewModel.startNewEventEdition(ScenarioPage.MORE))

        verify(exactly = 0) { mockEditionRepository.startEventEdition(any()) }
    }
}
