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
package com.buzbuz.smartautoclicker.core.common.backup.domain

import android.content.ContentResolver
import android.content.Context
import android.graphics.Point
import android.net.Uri
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.backup.utils.conditionFileName
import com.buzbuz.smartautoclicker.core.common.backup.utils.dumbScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.smartScenario
import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.database.dao.ScenarioDao
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.domain.IRepository
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbDatabase
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioDao
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioWithActions
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

import java.io.File
import java.io.FileNotFoundException

/** Test the [BackupRepository] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class BackupRepositoryTests {

    private companion object {
        private val SCREEN_SIZE = Point(1080, 2400)
        private val DUMB_SCENARIO = dumbScenario(id = 1L)
        private val SMART_SCENARIO = smartScenario(id = 2L)
    }

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val zipUri: Uri = Uri.parse("content://backup/backup.zip")

    private val contentResolver: ContentResolver = mockk()
    private val context: Context = mockk()
    private val dumbScenarioDao: DumbScenarioDao = mockk()
    private val dumbDatabase: DumbDatabase = mockk()
    private val dumbRepository: IDumbRepository = mockk()
    private val scenarioDao: ScenarioDao = mockk()
    private val smartDatabase: ClickDatabase = mockk()
    private val smartRepository: IRepository = mockk()

    private lateinit var zipFile: File
    private lateinit var repository: BackupRepository

    @Before
    fun setUp() {
        zipFile = File(tempFolder.root, "backup.zip")
        val appDataDir = tempFolder.newFolder("appData")
        File(appDataDir, conditionFileName(1L)).writeBytes(byteArrayOf(1, 2, 3))

        every { context.filesDir } returns appDataDir
        every { context.contentResolver } returns contentResolver
        every { contentResolver.openOutputStream(zipUri, "wt") } answers { zipFile.outputStream() }
        every { contentResolver.openInputStream(zipUri) } answers { zipFile.inputStream() }

        every { dumbDatabase.dumbScenarioDao() } returns dumbScenarioDao
        coEvery { dumbScenarioDao.getDumbScenariosWithAction(any()) } returns null
        coEvery { dumbScenarioDao.getDumbScenariosWithAction(DUMB_SCENARIO.scenario.id) } returns DUMB_SCENARIO

        every { smartDatabase.scenarioDao() } returns scenarioDao
        coEvery { scenarioDao.getCompleteScenario(any()) } returns null
        coEvery { scenarioDao.getCompleteScenario(SMART_SCENARIO.scenario.id) } returns SMART_SCENARIO

        coEvery { dumbRepository.addDumbScenarioCopy(any<DumbScenarioWithActions>()) } returns 10L
        coEvery { smartRepository.addScenarioCopy(any<CompleteScenario>()) } returns 20L

        repository = BackupRepository(context, dumbDatabase, dumbRepository, smartDatabase, smartRepository)
    }

    @Test
    fun createScenarioBackup() = runTest {
        val states = repository.createScenarioBackup(
            zipFileUri = zipUri,
            dumbScenarios = listOf(DUMB_SCENARIO.scenario.id),
            smartScenarios = listOf(SMART_SCENARIO.scenario.id),
            screenSize = SCREEN_SIZE,
        ).toList()

        assertEquals(Backup.Completed(successCount = 2, failureCount = 0, compatWarning = false), states.last())
        assertEquals(List(3) { Backup.Loading::class }, states.dropLast(1).map { it::class })
    }

    @Test
    fun createScenarioBackup_unknownScenarios_areSkipped() = runTest {
        val states = repository.createScenarioBackup(
            zipFileUri = zipUri,
            dumbScenarios = listOf(DUMB_SCENARIO.scenario.id, 99L),
            smartScenarios = listOf(98L),
            screenSize = SCREEN_SIZE,
        ).toList()

        assertEquals(Backup.Completed(successCount = 1, failureCount = 0, compatWarning = false), states.last())
    }

    @Test
    fun createScenarioBackup_error() = runTest {
        every { contentResolver.openOutputStream(zipUri, "wt") } throws FileNotFoundException()

        val states = repository.createScenarioBackup(
            zipFileUri = zipUri,
            dumbScenarios = listOf(DUMB_SCENARIO.scenario.id),
            smartScenarios = emptyList(),
            screenSize = SCREEN_SIZE,
        ).toList()

        assertEquals(Backup.Error, states.last())
    }

    @Test
    fun restoreScenarioBackup() = runTest {
        createBackup()

        val states = repository.restoreScenarioBackup(zipUri, SCREEN_SIZE).toList()

        assertEquals(Backup.Completed(successCount = 2, failureCount = 0, compatWarning = false), states.last())
        assertEquals(Backup.Verification, states[states.lastIndex - 1])
        coVerify(exactly = 1) { dumbRepository.addDumbScenarioCopy(DUMB_SCENARIO) }
        coVerify(exactly = 1) { smartRepository.addScenarioCopy(SMART_SCENARIO) }
    }

    @Test
    fun restoreScenarioBackup_differentScreenSize() = runTest {
        createBackup()

        val states = repository.restoreScenarioBackup(zipUri, Point(1440, 3200)).toList()

        assertEquals(Backup.Completed(successCount = 2, failureCount = 0, compatWarning = true), states.last())
    }

    @Test
    fun restoreScenarioBackup_insertionFailures() = runTest {
        createBackup()
        coEvery { dumbRepository.addDumbScenarioCopy(any<DumbScenarioWithActions>()) } returns null

        val states = repository.restoreScenarioBackup(zipUri, SCREEN_SIZE).toList()

        assertEquals(Backup.Completed(successCount = 1, failureCount = 1, compatWarning = false), states.last())
    }

    @Test
    fun restoreScenarioBackup_error() = runTest {
        every { contentResolver.openInputStream(zipUri) } throws FileNotFoundException()

        val states = repository.restoreScenarioBackup(zipUri, SCREEN_SIZE).toList()

        assertEquals(Backup.Error, states.last())
    }

    private suspend fun createBackup() {
        repository.createScenarioBackup(
            zipFileUri = zipUri,
            dumbScenarios = listOf(DUMB_SCENARIO.scenario.id),
            smartScenarios = listOf(SMART_SCENARIO.scenario.id),
            screenSize = SCREEN_SIZE,
        ).toList()
    }
}
