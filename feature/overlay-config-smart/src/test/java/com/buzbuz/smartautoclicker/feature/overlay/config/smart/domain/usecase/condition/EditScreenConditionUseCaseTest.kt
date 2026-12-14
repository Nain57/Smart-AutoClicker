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

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EditScreenConditionUseCaseTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<ScreenCondition>(null, hasChanged = false, canBeSaved = false))
    private val isEditingConditionFlow = MutableStateFlow(true)

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var useCase: EditScreenConditionUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingCondition } returns isEditingConditionFlow
        every { mockEditionState.editedScreenConditionState } returns editedConditionStateFlow
        every { mockEditionState.getEditedCondition<ScreenCondition>() } answers { editedConditionStateFlow.value.value }
        every { mockEditionRepository.updateEditedCondition(any()) } answers {
            editedConditionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }

        useCase = EditScreenConditionUseCase(mockEditionRepository)
    }

    @Test
    fun `edited condition state is the one of the edition`() {
        assertSame(editedConditionStateFlow, useCase.editedConditionState)
    }

    @Test
    fun `edition end is notified after a delay`() = runTest {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase.isEditingCondition.toList(values) }

        advanceTimeBy(1_001)
        isEditingConditionFlow.value = false
        advanceTimeBy(500)
        assertEquals(listOf(true), values)

        advanceTimeBy(501)
        assertEquals(listOf(true, false), values)
    }

    @Test
    fun `short edition interruption is ignored`() = runTest {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase.isEditingCondition.toList(values) }

        advanceTimeBy(1_001)
        isEditingConditionFlow.value = false
        advanceTimeBy(100)
        isEditingConditionFlow.value = true
        advanceTimeBy(2_000)

        assertFalse(false in values)
    }

    @Test
    fun `condition references are checked in the edition`() {
        every { mockEditionState.isEditedConditionReferencedByAction() } returns true
        assertTrue(useCase.isReferencedByAction())

        every { mockEditionState.isEditedConditionReferencedByAction() } returns false
        assertFalse(useCase.isReferencedByAction())
    }

    @Test
    fun `edited condition is the one of the edition`() {
        assertNull(useCase.getEditedCondition())

        val condition = imageCondition()
        setEditedCondition(condition)

        assertSame(condition, useCase.getEditedCondition())
    }

    @Test
    fun `edited condition of the requested type is updated`() {
        val condition = imageCondition()
        setEditedCondition(condition)

        useCase.updateEditedCondition<ScreenCondition.Image> { it.copy(name = "New name") }

        verify { mockEditionRepository.updateEditedCondition(condition.copy(name = "New name")) }
    }

    @Test
    fun `edited condition of another type is not updated`() {
        setEditedCondition(imageCondition())

        useCase.updateEditedCondition<ScreenCondition.Color> { it.copy(name = "New name") }

        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `nothing is updated without an edited condition`() {
        useCase.updateEditedCondition<ScreenCondition.Image> { it.copy(name = "New name") }

        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `name is set for each condition type`() {
        allConditionTypes().forEach { condition ->
            setEditedCondition(condition)

            useCase.setName("New name")

            assertEquals("New name", editedConditionStateFlow.value.value?.name)
        }
    }

    @Test
    fun `threshold is set for each condition type`() {
        allConditionTypes().forEach { condition ->
            setEditedCondition(condition)

            useCase.setThreshold(12)

            assertEquals(12, (editedConditionStateFlow.value.value as ScreenCondition).threshold)
        }
    }

    @Test
    fun `should be detected is toggled`() {
        setEditedCondition(imageCondition())

        useCase.toggleShouldBeDetected()
        assertFalse((editedConditionStateFlow.value.value as ScreenCondition).shouldBeDetected)

        useCase.toggleShouldBeDetected()
        assertTrue((editedConditionStateFlow.value.value as ScreenCondition).shouldBeDetected)
    }

    @Test
    fun `should be detected is toggled for number conditions`() {
        setEditedCondition(numberCondition())

        useCase.toggleShouldBeDetected()
        assertFalse((editedConditionStateFlow.value.value as ScreenCondition).shouldBeDetected)

        useCase.toggleShouldBeDetected()
        assertTrue((editedConditionStateFlow.value.value as ScreenCondition).shouldBeDetected)
    }

    @Test
    fun `common fields are not set without an edited condition`() {
        useCase.setName("New name")
        useCase.setThreshold(12)
        useCase.toggleShouldBeDetected()

        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `save, delete and discard end the edition`() {
        useCase.saveEditedCondition()
        verify { mockEditionRepository.upsertEditedCondition() }

        useCase.deleteEditedCondition()
        verify { mockEditionRepository.deleteEditedCondition() }

        useCase.discardEditedCondition()
        verify { mockEditionRepository.stopConditionEdition() }
    }

    private fun setEditedCondition(condition: ScreenCondition) {
        editedConditionStateFlow.value = EditedElementState(condition, hasChanged = false, canBeSaved = true)
    }

    private fun imageCondition() = ScreenCondition.Image(
        id = Identifier(id = 1L),
        eventId = Identifier(id = 2L),
        name = "Image",
        threshold = 4,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )

    private fun numberCondition() = ScreenCondition.Number(
        id = Identifier(id = 3L),
        eventId = Identifier(id = 2L),
        name = "Number",
        threshold = 4,
        shouldBeDetected = true,
        priority = 0,
        detectionArea = Rect(0, 0, 10, 10),
        comparisonOperation = ComparisonOperation.EQUALS,
        counterValue = CounterOperationValue.Number(1.0),
    )

    private fun allConditionTypes(): List<ScreenCondition> = listOf(
        imageCondition(),
        numberCondition(),
        ScreenCondition.Color(
            id = Identifier(id = 4L),
            eventId = Identifier(id = 2L),
            name = "Color",
            threshold = 4,
            shouldBeDetected = true,
            priority = 0,
            color = 0xFFFF0000.toInt(),
            detectionArea = Rect(0, 0, 1, 1),
        ),
        ScreenCondition.Text(
            id = Identifier(id = 5L),
            eventId = Identifier(id = 2L),
            name = "Text",
            threshold = 4,
            shouldBeDetected = true,
            priority = 0,
            text = "Victory",
            detectionArea = Rect(0, 0, 10, 10),
            alphabet = OCRAlphabet.LATIN,
        ),
    )
}
