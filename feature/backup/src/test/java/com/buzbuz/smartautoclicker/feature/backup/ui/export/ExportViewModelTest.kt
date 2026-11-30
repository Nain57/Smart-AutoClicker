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
package com.buzbuz.smartautoclicker.feature.backup.ui.export

import android.graphics.Point
import android.net.Uri

import com.buzbuz.smartautoclicker.core.common.backup.domain.BackupRepository
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ExportProgress
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ExportStep
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortSettings
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.backup.domain.ExportableScenario
import com.buzbuz.smartautoclicker.feature.backup.domain.ExportableScenarios
import com.buzbuz.smartautoclicker.feature.backup.domain.GetExportableScenariosUseCase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class ExportViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val exportableFlow = MutableStateFlow(exportable())
    private val exportProgressFlow = MutableSharedFlow<ExportProgress>()

    private val mockGetExportableScenarios: GetExportableScenariosUseCase = mockk()
    private val mockBackupRepository: BackupRepository = mockk()
    private val mockSettingsRepository: SettingsRepository = mockk(relaxed = true)
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()
    private val screenSize: Point = mockk()
    private val fileUri: Uri = mockk()

    private lateinit var viewModel: ExportViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        every { mockGetExportableScenarios() } returns exportableFlow
        coEvery { mockBackupRepository.estimateExportSize(any(), any()) } answers {
            (firstArg<Collection<Long>>().size + secondArg<Collection<Long>>().size) * 1_000L
        }
        every { mockBackupRepository.exportScenarios(any(), any(), any(), any()) } returns exportProgressFlow
        every { mockDisplayConfigManager.displayConfig.sizePx } returns screenSize

        viewModel = ExportViewModel(
            getExportableScenarios = mockGetExportableScenarios,
            backupRepository = mockBackupRepository,
            settingsRepository = mockSettingsRepository,
            displayConfigManager = mockDisplayConfigManager,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // region selection

    @Test
    fun `uiState is null until subscribed`() {
        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `initial state lists the scenarios without selection`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(SMART_1, DUMB_1)

        val state = selectingState()
        assertEquals(listOf(SMART_1, DUMB_1), state.items.map { it.scenario })
        assertTrue(state.items.none { it.isSelected })
        assertEquals(0, state.selectedCount)
        assertFalse(state.canExport)
        assertFalse(state.isAllSelected)
        assertNull(state.sizeEstimateBytes)
        assertTrue(state.hasExportableScenarios)
        assertEquals(SORT_SETTINGS, state.sortSettings)
    }

    @Test
    fun `no exportable scenario is reported`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(exportableCount = 0)

        assertFalse(selectingState().hasExportableScenarios)
    }

    @Test
    fun `toggleSelection selects then unselects a scenario`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(SMART_1, DUMB_1)

        viewModel.toggleSelection(item(SMART_1))
        assertEquals(listOf(true, false), selectingState().items.map { it.isSelected })
        assertEquals(1, selectingState().selectedCount)
        assertTrue(selectingState().canExport)

        viewModel.toggleSelection(item(SMART_1))
        assertEquals(0, selectingState().selectedCount)
    }

    @Test
    fun `smart and dumb scenarios with the same id are selected separately`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(SMART_1, DUMB_1)

        viewModel.toggleSelection(item(DUMB_1))

        assertEquals(listOf(false, true), selectingState().items.map { it.isSelected })
    }

    @Test
    fun `toggleSelectAll selects all scenarios, then unselects them`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(SMART_1, DUMB_1, SMART_2)
        viewModel.toggleSelection(item(DUMB_1))

        viewModel.toggleSelectAll()
        assertTrue(selectingState().isAllSelected)
        assertEquals(3, selectingState().selectedCount)

        viewModel.toggleSelectAll()
        assertEquals(0, selectingState().selectedCount)
    }

    @Test
    fun `scenarios hidden by the filters are not counted in the selection`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(SMART_1, DUMB_1)
        viewModel.toggleSelectAll()

        exportableFlow.value = exportable(SMART_1, exportableCount = 2)
        assertEquals(1, selectingState().selectedCount)
        assertTrue(selectingState().isAllSelected)

        exportableFlow.value = exportable(SMART_1, DUMB_1)
        assertEquals(2, selectingState().selectedCount)
    }

    @Test
    fun `size estimate is computed after a delay for the selected scenarios`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(SMART_1, DUMB_1)

        viewModel.toggleSelection(item(SMART_1))
        viewModel.toggleSelection(item(DUMB_1))
        assertNull(selectingState().sizeEstimateBytes)

        advanceTimeBy(500)
        assertEquals(2_000L, selectingState().sizeEstimateBytes)
        coVerify(exactly = 1) { mockBackupRepository.estimateExportSize(listOf(1L), listOf(1L)) }
    }

    @Test
    fun `size estimate is cleared without selection`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(SMART_1)
        viewModel.toggleSelection(item(SMART_1))
        advanceUntilIdle()

        viewModel.toggleSelection(item(SMART_1))
        advanceUntilIdle()

        assertNull(selectingState().sizeEstimateBytes)
    }

    @Test
    fun `sort and filter updates are saved in the settings`() {
        viewModel.updateSortType(ScenarioSortType.MOST_USED)
        viewModel.updateSortOrder(true)
        viewModel.updateSmartVisible(false)
        viewModel.updateDumbVisible(false)

        verify { mockSettingsRepository.setScenarioSortType(ScenarioSortType.MOST_USED) }
        verify { mockSettingsRepository.setScenarioSortOrder(true) }
        verify { mockSettingsRepository.setScenarioSortShowSmart(false) }
        verify { mockSettingsRepository.setScenarioSortShowDumb(false) }
    }

    @Test
    fun `default file name contains the current date`() {
        val calendar = Calendar.getInstance(TimeZone.getDefault()).apply { set(2026, Calendar.NOVEMBER, 30, 12, 0) }

        assertEquals("klickr_backup_2026-11-30.zip", viewModel.getDefaultFileName(calendar.timeInMillis))
    }

    // endregion

    // region export

    @Test
    fun `startExport without selection does nothing`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(SMART_1)

        viewModel.startExport(fileUri)

        assertTrue(viewModel.uiState.value is ExportUiState.Selecting)
        verify(exactly = 0) { mockBackupRepository.exportScenarios(any(), any(), any(), any()) }
    }

    @Test
    fun `startExport exports the visible selected scenarios`() = runTest {
        collectUiState()
        exportableFlow.value = exportable(SMART_1, DUMB_1, SMART_2)
        viewModel.toggleSelectAll()
        exportableFlow.value = exportable(SMART_1, DUMB_1, exportableCount = 3)
        advanceUntilIdle()

        viewModel.startExport(fileUri)

        verify { mockBackupRepository.exportScenarios(fileUri, listOf(1L), listOf(1L), screenSize) }
        assertEquals(
            ExportUiState.Exporting(
                scenarioCount = 2,
                sizeBytes = 2_000L,
                step = ExportStep.WRITING_SCENARIOS,
                done = 0,
                total = 2,
                progress = 0f,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `export progress is mapped to the exporting state`() = runTest {
        collectUiState()
        startExportOf(SMART_1)

        exportProgressFlow.emit(ExportProgress.Running(ExportStep.PACKING_IMAGES, 3, 4, 4, 5))

        val state = viewModel.uiState.value as ExportUiState.Exporting
        assertEquals(ExportStep.PACKING_IMAGES, state.step)
        assertEquals(3, state.done)
        assertEquals(4, state.total)
        assertEquals(0.8f, state.progress)
    }

    @Test
    fun `selection is ignored while exporting`() = runTest {
        collectUiState()
        startExportOf(SMART_1)

        viewModel.toggleSelection(item(SMART_1))
        viewModel.toggleSelectAll()
        viewModel.startExport(fileUri)

        assertTrue(viewModel.uiState.value is ExportUiState.Exporting)
        verify(exactly = 1) { mockBackupRepository.exportScenarios(any(), any(), any(), any()) }
    }

    @Test
    fun `export done shows the file and the number of images`() = runTest {
        collectUiState()
        startExportOf(SMART_1)
        val file = fileInfo(sizeBytes = 1_234L)

        exportProgressFlow.emit(ExportProgress.Running(ExportStep.WRITING_SCENARIOS, 1, 1, 1, 5))
        exportProgressFlow.emit(ExportProgress.Running(ExportStep.PACKING_IMAGES, 4, 4, 5, 5))
        exportProgressFlow.emit(ExportProgress.Done(file, scenarioCount = 1))

        assertEquals(
            ExportUiState.Exported(scenarioCount = 1, sizeBytes = 1_234L, imageCount = 4, file = file),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `export done without file size keeps the estimate`() = runTest {
        collectUiState()
        startExportOf(SMART_1)

        exportProgressFlow.emit(ExportProgress.Done(fileInfo(sizeBytes = null), scenarioCount = 1))

        val state = viewModel.uiState.value as ExportUiState.Exported
        assertEquals(1_000L, state.sizeBytes)
        assertEquals(0, state.imageCount)
    }

    @Test
    fun `export error shows the cause, and retry goes back to the same selection`() = runTest {
        collectUiState()
        startExportOf(SMART_1)

        exportProgressFlow.emit(ExportProgress.Error(BackupError.NO_SPACE))
        assertEquals(
            ExportUiState.Failed(scenarioCount = 1, sizeBytes = 1_000L, cause = BackupError.NO_SPACE),
            viewModel.uiState.value,
        )

        viewModel.retry()
        val state = selectingState()
        assertEquals(1, state.selectedCount)
        assertTrue(state.items.first().isSelected)
    }

    @Test
    fun `retry is ignored while exporting`() = runTest {
        collectUiState()
        startExportOf(SMART_1)

        viewModel.retry()

        assertTrue(viewModel.uiState.value is ExportUiState.Exporting)
    }

    // endregion

    // region helpers

    private fun TestScope.collectUiState() {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    private fun TestScope.startExportOf(scenario: ExportableScenario) {
        exportableFlow.value = exportable(scenario)
        viewModel.toggleSelection(item(scenario))
        advanceUntilIdle()
        viewModel.startExport(fileUri)
    }

    private fun selectingState(): ExportUiState.Selecting =
        viewModel.uiState.value as ExportUiState.Selecting

    private fun item(scenario: ExportableScenario): ExportItem =
        ExportItem(scenario = scenario, isSelected = false)

    private fun fileInfo(sizeBytes: Long?): BackupFileInfo =
        BackupFileInfo(
            uri = fileUri,
            name = "klickr_backup_2026-11-30.zip",
            sizeBytes = sizeBytes,
            createdAtMs = null,
            location = "Documents",
        )

    // endregion
}

private val SORT_SETTINGS = ScenarioSortSettings(
    type = ScenarioSortType.NAME,
    inverted = false,
    showSmartScenario = true,
    showDumbScenario = true,
)

private val SMART_1 = ExportableScenario.Smart(
    key = ScenarioKey(ScenarioKey.Type.SMART, 1),
    name = "Smart 1",
    lastStartTimestamp = 0,
    startCount = 0,
    eventCount = 4,
    groupCount = 2,
)

private val SMART_2 = SMART_1.copy(key = ScenarioKey(ScenarioKey.Type.SMART, 2), name = "Smart 2")

private val DUMB_1 = ExportableScenario.Dumb(
    key = ScenarioKey(ScenarioKey.Type.DUMB, 1),
    name = "Dumb 1",
    lastStartTimestamp = 0,
    startCount = 0,
    actionCount = 3,
    repeatCount = 1,
)

private fun exportable(vararg scenarios: ExportableScenario, exportableCount: Int = scenarios.size) =
    ExportableScenarios(sortSettings = SORT_SETTINGS, scenarios = scenarios.toList(), exportableCount = exportableCount)
