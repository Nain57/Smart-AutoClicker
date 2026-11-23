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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.availability

import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class IsEventCopyAvailableUseCaseTest {

    private val allEditedEventsFlow = MutableStateFlow<List<Event>>(emptyList())
    private val eventsCountFlow = MutableStateFlow(0)

    private val mockEditionState: IEditionState = mockk()
    private val mockEditionRepository: EditionRepository = mockk {
        every { editionState } returns mockEditionState
    }
    private val mockSmartRepository: SmartRepository = mockk()

    private lateinit var useCase: IsEventCopyAvailableUseCase

    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setUp() {
        every { mockEditionState.allEditedEventsFlow } returns allEditedEventsFlow
        every { mockSmartRepository.eventsCount } returns eventsCountFlow
        useCase = IsEventCopyAvailableUseCase(
            dispatcherIo = UnconfinedTestDispatcher(),
            editionRepository = mockEditionRepository,
            smartRepository = mockSmartRepository,
        )
    }

    @Test
    fun `no edited events and no db events returns false`() = runTest {
        allEditedEventsFlow.value = emptyList()
        eventsCountFlow.value = 0

        assertFalse(useCase().first())
    }

    @Test
    fun `edited events exist returns true`() = runTest {
        allEditedEventsFlow.value = listOf(mockk(relaxed = true))
        eventsCountFlow.value = 0

        assertTrue(useCase().first())
    }

    @Test
    fun `database events exist returns true`() = runTest {
        allEditedEventsFlow.value = emptyList()
        eventsCountFlow.value = 3

        assertTrue(useCase().first())
    }
}
