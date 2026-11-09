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
package com.buzbuz.smartautoclicker.feature.launcher.ui.backup

import android.app.Application
import android.net.Uri
import android.os.Build

import androidx.lifecycle.SavedStateHandle

import com.buzbuz.smartautoclicker.core.common.backup.domain.Backup
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.BackupScenariosUseCase

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q], application = Application::class)
class BackupViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockBackupScenarios: BackupScenariosUseCase = mockk()
    private val mockUri: Uri = mockk()

    private val backupFlow = MutableSharedFlow<Backup>()

    private lateinit var viewModel: BackupViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { mockBackupScenarios.import(any()) } returns backupFlow
        every { mockBackupScenarios.export(any(), any(), any()) } returns backupFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state waits for the file selection`() {
        createViewModel(isImport = true)

        val state = viewModel.uiState.value
        assertTrue(state.isImport)
        assertEquals(BackupStep.FileSelection, state.step)
        assertTrue(state.canBeCancelled)
        assertFalse(state.canBeClosed)
    }

    @Test
    fun `import is started with the selected file`() = runTest {
        createViewModel(isImport = true)

        viewModel.startBackup(mockUri)

        verify(exactly = 1) { mockBackupScenarios.import(mockUri) }
        verify(exactly = 0) { mockBackupScenarios.export(any(), any(), any()) }
    }

    @Test
    fun `export is started with the scenarios of the route`() = runTest {
        createViewModel(isImport = false, smartIds = longArrayOf(1L, 2L), dumbIds = longArrayOf(3L))

        viewModel.startBackup(mockUri)

        verify(exactly = 1) { mockBackupScenarios.export(mockUri, listOf(3L), listOf(1L, 2L)) }
        verify(exactly = 0) { mockBackupScenarios.import(any()) }
    }

    @Test
    fun `backup can't be started twice`() = runTest {
        createViewModel(isImport = true)

        viewModel.startBackup(mockUri)
        viewModel.startBackup(mockUri)

        verify(exactly = 1) { mockBackupScenarios.import(any()) }
    }

    @Test
    fun `dialog can't be closed while the backup is running`() = runTest {
        createViewModel(isImport = true)

        viewModel.startBackup(mockUri)

        val state = viewModel.uiState.value
        assertEquals(BackupStep.Loading(progress = 0, maxProgress = 0), state.step)
        assertFalse(state.canBeCancelled)
        assertFalse(state.canBeClosed)
    }

    @Test
    fun `loading progress is displayed`() = runTest {
        createViewModel(isImport = false)
        viewModel.startBackup(mockUri)

        backupFlow.emit(Backup.Loading(progress = 3, maxProgress = 7))

        assertEquals(BackupStep.Loading(progress = 3, maxProgress = 7), viewModel.uiState.value.step)
    }

    @Test
    fun `unknown loading progress is displayed as zero`() = runTest {
        createViewModel(isImport = true)
        viewModel.startBackup(mockUri)

        backupFlow.emit(Backup.Loading())

        assertEquals(BackupStep.Loading(progress = 0, maxProgress = 0), viewModel.uiState.value.step)
    }

    @Test
    fun `verification is displayed`() = runTest {
        createViewModel(isImport = true)
        viewModel.startBackup(mockUri)

        backupFlow.emit(Backup.Verification)

        val state = viewModel.uiState.value
        assertEquals(BackupStep.Verification, state.step)
        assertFalse(state.canBeCancelled)
        assertFalse(state.canBeClosed)
    }

    @Test
    fun `error can be cancelled`() = runTest {
        createViewModel(isImport = true)
        viewModel.startBackup(mockUri)

        backupFlow.emit(Backup.Error)

        val state = viewModel.uiState.value
        assertEquals(BackupStep.Error, state.step)
        assertTrue(state.canBeCancelled)
        assertFalse(state.canBeClosed)
    }

    @Test
    fun `completed backup can be closed`() = runTest {
        createViewModel(isImport = true)
        viewModel.startBackup(mockUri)

        backupFlow.emit(Backup.Completed(successCount = 4, failureCount = 1, compatWarning = true))

        val state = viewModel.uiState.value
        assertEquals(BackupStep.Completed(successCount = 4, failureCount = 1, compatWarning = true), state.step)
        assertFalse(state.canBeCancelled)
        assertTrue(state.canBeClosed)
    }

    private fun createViewModel(
        isImport: Boolean,
        smartIds: LongArray = longArrayOf(),
        dumbIds: LongArray = longArrayOf(),
    ) {
        viewModel = BackupViewModel(
            savedStateHandle = SavedStateHandle(
                mapOf(
                    "isImport" to isImport,
                    "smartScenarioIds" to smartIds,
                    "dumbScenarioIds" to dumbIds,
                )
            ),
            backupScenarios = mockBackupScenarios,
        )
    }
}
