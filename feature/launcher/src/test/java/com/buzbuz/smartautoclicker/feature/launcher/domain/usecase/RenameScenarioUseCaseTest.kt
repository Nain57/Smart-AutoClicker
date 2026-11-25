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
package com.buzbuz.smartautoclicker.feature.launcher.domain.usecase

import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository

import io.mockk.coVerify
import io.mockk.mockk

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RenameScenarioUseCaseTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockSmartRepository: SmartRepository = mockk(relaxed = true)
    private val mockDumbRepository: IDumbRepository = mockk(relaxed = true)

    private lateinit var useCase: RenameScenarioUseCase

    @Before
    fun setUp() {
        useCase = RenameScenarioUseCase(testDispatcher, mockSmartRepository, mockDumbRepository)
    }

    @Test
    fun `smart scenario is renamed with the smart repository`() = runTest(testDispatcher) {
        useCase(SCENARIO_ID, isSmart = true, NEW_NAME)

        coVerify(exactly = 1) { mockSmartRepository.renameScenario(SCENARIO_ID, NEW_NAME) }
        coVerify(exactly = 0) { mockDumbRepository.renameDumbScenario(any(), any()) }
    }

    @Test
    fun `dumb scenario is renamed with the dumb repository`() = runTest(testDispatcher) {
        useCase(SCENARIO_ID, isSmart = false, NEW_NAME)

        coVerify(exactly = 1) { mockDumbRepository.renameDumbScenario(SCENARIO_ID, NEW_NAME) }
        coVerify(exactly = 0) { mockSmartRepository.renameScenario(any(), any()) }
    }
}

private const val SCENARIO_ID = 42L
private const val NEW_NAME = "New name"
