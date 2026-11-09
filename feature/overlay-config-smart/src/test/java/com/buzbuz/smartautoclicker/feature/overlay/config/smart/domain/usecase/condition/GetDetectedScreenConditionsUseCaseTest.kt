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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition

import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetDetectedScreenConditionsUseCaseTest {

    private val editedEventScreenConditionsFlow =
        MutableStateFlow(EditedListState<ScreenCondition>(null, emptyList(), hasChanged = false, canBeSaved = true))

    private val mockEditionState: IEditionState = mockk()
    private val mockEditionRepository: EditionRepository = mockk()

    private lateinit var useCase: GetDetectedScreenConditionsUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.editedEventScreenConditionsState } returns editedEventScreenConditionsFlow

        useCase = GetDetectedScreenConditionsUseCase(mockEditionRepository)
    }

    @Test
    fun `no conditions when the event has no screen conditions`() = runTest {
        assertEquals(emptyList<ScreenCondition>(), useCase().first())
    }

    @Test
    fun `only the detected conditions are returned`() = runTest {
        val detected = colorCondition(id = 1L, shouldBeDetected = true)
        val undetected = colorCondition(id = 2L, shouldBeDetected = false)
        setEventConditions(detected, undetected)

        assertEquals(listOf(detected), useCase().first())
    }

    @Test
    fun `conditions are updated with the edited event`() = runTest {
        val first = colorCondition(id = 1L, shouldBeDetected = true)
        val second = colorCondition(id = 2L, shouldBeDetected = true)
        setEventConditions(first)
        assertEquals(listOf(first), useCase().first())

        setEventConditions(first, second)
        assertEquals(listOf(first, second), useCase().first())
    }

    private fun setEventConditions(vararg conditions: ScreenCondition) {
        editedEventScreenConditionsFlow.value = EditedListState(
            value = conditions.toList(),
            itemValidity = conditions.map { true },
            hasChanged = false,
            canBeSaved = true,
        )
    }

    private fun colorCondition(id: Long, shouldBeDetected: Boolean) = ScreenCondition.Color(
        id = Identifier(id = id),
        eventId = Identifier(id = 10L),
        name = "Color $id",
        threshold = 4,
        shouldBeDetected = shouldBeDetected,
        priority = 0,
        color = 0xFFFF0000.toInt(),
        detectionArea = Rect(0, 0, 1, 1),
    )
}
