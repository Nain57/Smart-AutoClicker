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
package com.buzbuz.smartautoclicker.feature.backup.ui.importing

import android.graphics.Point
import android.net.Uri

import androidx.lifecycle.SavedStateHandle

import com.buzbuz.smartautoclicker.core.common.backup.domain.BackupRepository
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupContent
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItem
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemSummary
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupReadResult
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportProgress
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportSelection
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify

import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockBackupRepository: BackupRepository = mockk()
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()
    private val screenSize: Point = mockk()

    private val fileUri: Uri = mockk()
    private val otherFileUri: Uri = mockk()
    private val fileInfo = BackupFileInfo(fileUri, "backup.zip", 1_000L, null, null)
    private val contentFileInfo = fileInfo.copy(createdAtMs = 42L)
    private val importProgressFlow = MutableSharedFlow<ImportProgress>()

    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var viewModel: ImportViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        mockkStatic(Uri::class)
        every { Uri.parse(FILE_URI) } returns fileUri
        every { fileUri.toString() } returns FILE_URI
        every { otherFileUri.toString() } returns OTHER_FILE_URI

        every { mockDisplayConfigManager.displayConfig.sizePx } returns screenSize
        coEvery { mockBackupRepository.getBackupFileInfo(any()) } returns fileInfo
        mockReadResult(BackupReadResult.Success(content(SMART_1, DUMB_2, NEWER_3, DAMAGED_4)))
        every { mockBackupRepository.importScenarios(any(), any(), any()) } returns importProgressFlow

        savedStateHandle = SavedStateHandle(mapOf("fileUri" to FILE_URI))
    }

    @After
    fun tearDown() {
        unmockkStatic(Uri::class)
        Dispatchers.resetMain()
    }

    // region reading

    @Test
    fun `the backup of the route is read with the screen size`() {
        createViewModel()

        coVerify(exactly = 1) { mockBackupRepository.readBackup(fileUri, screenSize) }
    }

    @Test
    fun `the file info is shown while reading`() {
        val result = CompletableDeferred<BackupReadResult>()
        coEvery { mockBackupRepository.readBackup(any(), any()) } coAnswers { result.await() }
        createViewModel()

        assertEquals(ImportUiState.Reading(fileInfo), viewModel.uiState.value)
    }

    @Test
    fun `read error shows the cause`() {
        mockReadResult(BackupReadResult.Error(BackupError.NOT_A_BACKUP))
        createViewModel()

        assertEquals(ImportUiState.ReadFailed(fileInfo, BackupError.NOT_A_BACKUP), viewModel.uiState.value)
    }

    @Test
    fun `preview lists all scenarios, importable ones selected`() {
        createViewModel()

        val state = previewState()
        assertEquals(contentFileInfo, state.file)
        assertEquals(listOf(SMART_1.key, DUMB_2.key, NEWER_3.key, DAMAGED_4.key), state.items.map { it.key })
        assertEquals(listOf(true, true, false, false), state.items.map { it.isSelected })
        assertEquals(2, state.selectedCount)
        assertEquals(2, state.importableCount)
        assertEquals(2, state.notImportableCount)
        assertTrue(state.isAllSelected)
        assertTrue(state.canImport)
    }

    @Test
    fun `screen size mismatch is only shown for importable scenarios`() {
        mockReadResult(BackupReadResult.Success(content(
            SMART_1.copy(screenSizeMismatch = true),
            NEWER_3.copy(screenSizeMismatch = true),
        )))
        createViewModel()

        assertEquals(listOf(true, false), previewState().items.map { it.screenSizeMismatch })
    }

    @Test
    fun `empty backup has nothing to import`() {
        mockReadResult(BackupReadResult.Success(content()))
        createViewModel()

        val state = previewState()
        assertTrue(state.items.isEmpty())
        assertFalse(state.canImport)
        assertFalse(state.isAllSelected)
    }

    @Test
    fun `changeFile reads the new file and resets the selection and the renames`() {
        createViewModel()
        viewModel.toggleSelection(previewItem(SMART_1.key))
        rename(DUMB_2.key, "Renamed")

        viewModel.changeFile(otherFileUri)

        coVerify(exactly = 1) { mockBackupRepository.readBackup(otherFileUri, screenSize) }
        assertEquals(OTHER_FILE_URI, savedStateHandle.get<String>("fileUri"))
        val state = previewState()
        assertEquals(2, state.selectedCount)
        assertTrue(state.items.none { it.isRenamed })
    }

    // endregion

    // region selection

    @Test
    fun `toggleSelection unselects then selects a scenario`() {
        createViewModel()

        viewModel.toggleSelection(previewItem(SMART_1.key))
        assertFalse(previewItem(SMART_1.key).isSelected)
        assertEquals(1, previewState().selectedCount)

        viewModel.toggleSelection(previewItem(SMART_1.key))
        assertTrue(previewItem(SMART_1.key).isSelected)
    }

    @Test
    fun `not importable scenarios can't be selected`() {
        createViewModel()

        viewModel.toggleSelection(previewItem(NEWER_3.key))
        viewModel.toggleSelection(previewItem(DAMAGED_4.key))

        assertEquals(2, previewState().selectedCount)
    }

    @Test
    fun `toggleSelectAll unselects all, then selects all importable scenarios`() {
        createViewModel()

        viewModel.toggleSelectAll()
        assertEquals(0, previewState().selectedCount)
        assertFalse(previewState().canImport)

        viewModel.toggleSelectAll()
        assertEquals(listOf(true, true, false, false), previewState().items.map { it.isSelected })
    }

    @Test
    fun `toggleSelectAll selects all when some are unselected`() {
        createViewModel()
        viewModel.toggleSelection(previewItem(SMART_1.key))

        viewModel.toggleSelectAll()

        assertTrue(previewState().isAllSelected)
    }

    // endregion

    // region rename

    @Test
    fun `showRenameDialog opens with the current name`() {
        createViewModel()

        viewModel.showRenameDialog(previewItem(SMART_1.key))

        assertEquals(RenameDialogState(SMART_1.key, "Smart 1", "Smart 1"), viewModel.renameDialogState.value)
    }

    @Test
    fun `not importable scenarios can't be renamed`() {
        createViewModel()

        viewModel.showRenameDialog(previewItem(NEWER_3.key))
        viewModel.showRenameDialog(previewItem(DAMAGED_4.key))

        assertNull(viewModel.renameDialogState.value)
    }

    @Test
    fun `confirmRename changes the name, trimmed`() {
        createViewModel()

        rename(SMART_1.key, "  New name ")

        assertNull(viewModel.renameDialogState.value)
        assertEquals("New name", previewItem(SMART_1.key).name)
        assertTrue(previewItem(SMART_1.key).isRenamed)
    }

    @Test
    fun `a blank name can't be confirmed`() {
        createViewModel()
        viewModel.showRenameDialog(previewItem(SMART_1.key))

        viewModel.updateRenameDialogName("   ")
        viewModel.confirmRename()

        assertFalse(viewModel.renameDialogState.value!!.isNameValid)
        assertEquals("Smart 1", previewItem(SMART_1.key).name)
    }

    @Test
    fun `renaming back to the original name removes the rename`() {
        createViewModel()
        rename(SMART_1.key, "New name")

        viewModel.showRenameDialog(previewItem(SMART_1.key))
        assertEquals("New name", viewModel.renameDialogState.value!!.name)
        viewModel.updateRenameDialogName("Smart 1")
        viewModel.confirmRename()

        assertFalse(previewItem(SMART_1.key).isRenamed)
    }

    @Test
    fun `dismissRenameDialog keeps the name`() {
        createViewModel()
        viewModel.showRenameDialog(previewItem(SMART_1.key))
        viewModel.updateRenameDialogName("Other")

        viewModel.dismissRenameDialog()

        assertNull(viewModel.renameDialogState.value)
        assertEquals("Smart 1", previewItem(SMART_1.key).name)
    }

    // endregion

    // region import

    @Test
    fun `startImport imports the selected scenarios with their new names`() = runTest {
        mockReadResult(BackupReadResult.Success(content(SMART_1, DUMB_2, SMART_5, NEWER_3)))
        createViewModel()
        viewModel.toggleSelection(previewItem(SMART_5.key))
        rename(DUMB_2.key, "Renamed")
        rename(SMART_5.key, "Not selected")
        val selection = slot<ImportSelection>()
        every { mockBackupRepository.importScenarios(fileUri, any(), capture(selection)) } returns importProgressFlow

        viewModel.startImport()

        assertEquals(ImportSelection(setOf(SMART_1.key, DUMB_2.key), mapOf(DUMB_2.key to "Renamed")), selection.captured)
        assertEquals(
            ImportUiState.Importing(
                file = contentFileInfo,
                rows = listOf(
                    ImportStatusRow(SMART_1.key, "Smart 1", ImportStatus.WAITING, false),
                    ImportStatusRow(DUMB_2.key, "Renamed", ImportStatus.WAITING, false),
                ),
                currentName = null,
                scenarioIndex = 1,
                scenarioCount = 2,
                imagesDone = 0,
                imagesTotal = 3,
                progress = 0f,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `startImport does nothing without selection`() {
        createViewModel()
        viewModel.toggleSelectAll()

        viewModel.startImport()

        verify(exactly = 0) { mockBackupRepository.importScenarios(any(), any(), any()) }
        assertTrue(viewModel.uiState.value is ImportUiState.Preview)
    }

    @Test
    fun `import progress is shown on the rows`() = runTest {
        createViewModel()
        viewModel.startImport()

        importProgressFlow.emit(
            ImportProgress.Running(
                currentKey = DUMB_2.key,
                scenariosDone = 1,
                scenarioCount = 2,
                imagesDone = 3,
                imagesTotal = 3,
                statuses = linkedMapOf(SMART_1.key to ImportStatus.IMPORTED, DUMB_2.key to ImportStatus.IMPORTING),
            )
        )

        val state = viewModel.uiState.value as ImportUiState.Importing
        assertEquals("Dumb 2", state.currentName)
        assertEquals(2, state.scenarioIndex)
        assertEquals(3, state.imagesDone)
        assertEquals(0.8f, state.progress)
        assertEquals(listOf(ImportStatus.IMPORTED, ImportStatus.IMPORTING), state.rows.map { it.status })
    }

    @Test
    fun `selection and rename are locked during the import`() = runTest {
        createViewModel()
        val item = previewItem(SMART_1.key)
        viewModel.startImport()

        viewModel.toggleSelection(item)
        viewModel.showRenameDialog(item)
        viewModel.changeFile(otherFileUri)

        assertNull(viewModel.renameDialogState.value)
        assertTrue(viewModel.uiState.value is ImportUiState.Importing)
        coVerify(exactly = 0) { mockBackupRepository.readBackup(otherFileUri, any()) }
    }

    @Test
    fun `import done shows the result with the failures and the screen size mismatches`() = runTest {
        mockReadResult(BackupReadResult.Success(content(SMART_1, DUMB_2.copy(screenSizeMismatch = true), SMART_5)))
        createViewModel()
        viewModel.startImport()

        importProgressFlow.emit(
            ImportProgress.Done(
                importedIds = mapOf(SMART_1.key to 10L, DUMB_2.key to 11L),
                failedKeys = setOf(SMART_5.key),
                screenSizeMismatchKeys = setOf(DUMB_2.key),
            )
        )

        assertEquals(
            ImportUiState.Imported(
                file = contentFileInfo,
                rows = listOf(
                    ImportStatusRow(SMART_1.key, "Smart 1", ImportStatus.IMPORTED, false),
                    ImportStatusRow(DUMB_2.key, "Dumb 2", ImportStatus.IMPORTED, true),
                    ImportStatusRow(SMART_5.key, "Smart 5", ImportStatus.FAILED, false),
                ),
                importedCount = 2,
                imagesTotal = 4,
                hasScreenSizeMismatch = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `import error keeps the row statuses`() = runTest {
        createViewModel()
        viewModel.startImport()

        importProgressFlow.emit(
            ImportProgress.Error(
                cause = BackupError.NO_SPACE,
                importedIds = mapOf(SMART_1.key to 10L),
                statuses = linkedMapOf(SMART_1.key to ImportStatus.IMPORTED, DUMB_2.key to ImportStatus.WAITING),
            )
        )

        val state = viewModel.uiState.value as ImportUiState.ImportFailed
        assertEquals(BackupError.NO_SPACE, state.cause)
        assertEquals(listOf(ImportStatus.IMPORTED, ImportStatus.WAITING), state.rows.map { it.status })
    }

    // endregion

    private fun createViewModel() {
        viewModel = ImportViewModel(savedStateHandle, mockBackupRepository, mockDisplayConfigManager)
    }

    private fun mockReadResult(result: BackupReadResult) {
        coEvery { mockBackupRepository.readBackup(any(), any()) } returns result
    }

    private fun content(vararg items: BackupItem): BackupContent {
        val content: BackupContent = mockk()
        every { content.file } returns contentFileInfo
        every { content.items } returns items.toList()
        return content
    }

    private fun previewState(): ImportUiState.Preview = viewModel.uiState.value as ImportUiState.Preview

    private fun previewItem(key: ScenarioKey): ImportPreviewItem = previewState().items.first { it.key == key }

    private fun rename(key: ScenarioKey, name: String) {
        viewModel.showRenameDialog(previewItem(key))
        viewModel.updateRenameDialogName(name)
        viewModel.confirmRename()
    }

    private companion object {
        const val FILE_URI = "content://backup/backup.zip"
        const val OTHER_FILE_URI = "content://backup/other.zip"

        val SMART_1 = importable(ScenarioKey(ScenarioKey.Type.SMART, 1), "Smart 1", imageCount = 3)
        val DUMB_2 = importable(ScenarioKey(ScenarioKey.Type.DUMB, 2), "Dumb 2", imageCount = 0)
        val SMART_5 = importable(ScenarioKey(ScenarioKey.Type.SMART, 5), "Smart 5", imageCount = 1)
        val NEWER_3 = BackupItem(
            key = ScenarioKey(ScenarioKey.Type.SMART, 3),
            name = "Newer 3",
            summary = null,
            status = BackupItemStatus.NEWER_VERSION,
            screenSizeMismatch = false,
            imageCount = 0,
        )
        val DAMAGED_4 = BackupItem(
            key = ScenarioKey(ScenarioKey.Type.DUMB, 4),
            name = null,
            summary = null,
            status = BackupItemStatus.DAMAGED,
            screenSizeMismatch = false,
            imageCount = 0,
        )

        fun importable(key: ScenarioKey, name: String, imageCount: Int): BackupItem =
            BackupItem(
                key = key,
                name = name,
                summary =
                    if (key.type == ScenarioKey.Type.SMART) BackupItemSummary.Smart(eventCount = 2, groupCount = 1)
                    else BackupItemSummary.Dumb(actionCount = 3, repeatCount = 1, isRepeatInfinite = false),
                status = BackupItemStatus.IMPORTABLE,
                screenSizeMismatch = false,
                imageCount = imageCount,
            )
    }
}
