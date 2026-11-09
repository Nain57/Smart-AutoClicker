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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbScenario
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.toDumbActionDetails

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetEditedDumbActionsDetailsUseCaseTest {

    private val editedDumbScenario = MutableStateFlow<DumbScenario?>(null)
    private val mockDumbEditionRepository: DumbEditionRepository = mockk {
        every { editedDumbScenario } returns this@GetEditedDumbActionsDetailsUseCaseTest.editedDumbScenario
    }

    private lateinit var context: Context
    private lateinit var useCase: GetEditedDumbActionsDetailsUseCase

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        useCase = GetEditedDumbActionsDetailsUseCase(context, mockDumbEditionRepository)
    }

    @Test
    fun noEditedScenario_returnsNull() = runTest {
        assertNull(useCase(withPositions = true).first())
    }

    @Test
    fun editedScenario_returnsActionsDetailsInOrder() = runTest {
        val actions = listOf(testDumbPause(id = 1L), testDumbClick(id = 2L))
        editedDumbScenario.value = testDumbScenario(actions = actions)

        assertEquals(
            actions.map { it.toDumbActionDetails(context, withPositions = true) },
            useCase(withPositions = true).first(),
        )
    }

    @Test
    fun withPositions_clickDetailsContainsPosition() = runTest {
        editedDumbScenario.value = testDumbScenario(actions = listOf(testDumbClick()))

        val withPositions = useCase(withPositions = true).first()!!.single().detailsText
        val withoutPositions = useCase(withPositions = false).first()!!.single().detailsText

        assertTrue(withPositions.contains("[0, 0]"))
        assertEquals(context.getString(R.string.item_desc_dumb_action_duration, "50ms"), withoutPositions)
    }

    @Test
    fun invalidAction_detailsInError() = runTest {
        editedDumbScenario.value = testDumbScenario(actions = listOf(testDumbClick(name = "")))

        val details = useCase(withPositions = true).first()!!.single()

        assertTrue(details.haveError)
        assertEquals(context.getString(R.string.item_error_action_invalid_generic), details.detailsText)
    }
}
