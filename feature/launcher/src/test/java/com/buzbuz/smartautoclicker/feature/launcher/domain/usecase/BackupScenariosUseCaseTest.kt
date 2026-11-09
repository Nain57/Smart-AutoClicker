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

import android.graphics.Point
import android.net.Uri

import com.buzbuz.smartautoclicker.core.common.backup.domain.Backup
import com.buzbuz.smartautoclicker.core.common.backup.domain.BackupRepository
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupScenariosUseCaseTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockRepository: BackupRepository = mockk()
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()
    private val mockUri: Uri = mockk()
    private val screenSize: Point = mockk()

    private lateinit var useCase: BackupScenariosUseCase

    @Before
    fun setUp() {
        every { mockDisplayConfigManager.displayConfig.sizePx } returns screenSize
        every { mockRepository.restoreScenarioBackup(any(), any()) } returns flowOf(*BACKUP_STATES)
        every { mockRepository.createScenarioBackup(any(), any(), any(), any()) } returns flowOf(*BACKUP_STATES)

        useCase = BackupScenariosUseCase(testDispatcher, mockRepository, mockDisplayConfigManager)
    }

    @Test
    fun `import restores the backup with the screen size`() = runTest(testDispatcher) {
        assertEquals(BACKUP_STATES.toList(), useCase.import(mockUri).toList())

        verify(exactly = 1) { mockRepository.restoreScenarioBackup(mockUri, screenSize) }
        verify(exactly = 0) { mockRepository.createScenarioBackup(any(), any(), any(), any()) }
    }

    @Test
    fun `export creates the backup of the scenarios with the screen size`() = runTest(testDispatcher) {
        val dumbIds = listOf(1L, 2L)
        val smartIds = listOf(3L)

        assertEquals(BACKUP_STATES.toList(), useCase.export(mockUri, dumbIds, smartIds).toList())

        verify(exactly = 1) { mockRepository.createScenarioBackup(mockUri, dumbIds, smartIds, screenSize) }
        verify(exactly = 0) { mockRepository.restoreScenarioBackup(any(), any()) }
    }
}

private val BACKUP_STATES = arrayOf(
    Backup.Loading(1, 2),
    Backup.Completed(successCount = 2, failureCount = 0, compatWarning = false),
)
