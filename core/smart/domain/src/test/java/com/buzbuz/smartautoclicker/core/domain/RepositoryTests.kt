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
package com.buzbuz.smartautoclicker.core.domain

import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.domain.model.legacy.LegacyImageCondition
import com.buzbuz.smartautoclicker.core.domain.internal.Repository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.domain.model.scenario.ScenarioContent

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Tests for the [com.buzbuz.smartautoclicker.core.domain.internal.Repository]. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class RepositoryTests {

    private val legacyConditionsFlow = MutableStateFlow<List<LegacyImageCondition>>(emptyList())

    private lateinit var mockDataSource: ScenarioDataSource
    private lateinit var mockBitmapRepository: BitmapRepository

    /** Object under tests. */
    private lateinit var repository: Repository

    @Before
    fun setUp() {
        mockDataSource = mockk(relaxed = true)
        mockBitmapRepository = mockk(relaxed = true)
        every { mockDataSource.getLegacyImageConditionsFlow() } returns legacyConditionsFlow

        repository = Repository(mockDataSource, mockBitmapRepository)
    }

    @Test
    fun addScenario() = runTest {
        val scenario = newScenario()
        coEvery { mockDataSource.addScenario(scenario) } returns SCENARIO_ID

        assertEquals(SCENARIO_ID, repository.addScenario(scenario))
    }

    @Test
    fun deleteScenario_deletesOnlyUnusedBitmaps() = runTest {
        mockRemovedConditionsOnDelete(listOf(PATH_STILL_USED, PATH_UNUSED))
        coEvery { mockDataSource.getImageConditionPathUsageCount(PATH_STILL_USED) } returns 1
        coEvery { mockDataSource.getImageConditionPathUsageCount(PATH_UNUSED) } returns 0

        repository.deleteScenario(Identifier(databaseId = SCENARIO_ID))

        coVerify(exactly = 1) { mockBitmapRepository.deleteImageConditionBitmaps(listOf(PATH_UNUSED)) }
    }

    @Test
    fun deleteScenario_allBitmapsStillUsed() = runTest {
        mockRemovedConditionsOnDelete(listOf(PATH_STILL_USED))
        coEvery { mockDataSource.getImageConditionPathUsageCount(PATH_STILL_USED) } returns 1

        repository.deleteScenario(Identifier(databaseId = SCENARIO_ID))

        coVerify(exactly = 0) { mockBitmapRepository.deleteImageConditionBitmaps(any()) }
    }

    @Test
    fun addScenarioCopy_content() = runTest {
        val content = newContent()
        coEvery { mockDataSource.addCompleteScenario(content, any()) } returns SCENARIO_ID

        assertEquals(SCENARIO_ID, repository.addScenarioCopy(content))
    }

    @Test
    fun addScenarioCopy_byId_renamesCopy() = runTest {
        val insertedContent = slot<ScenarioContent>()
        coEvery { mockDataSource.getScenarioContentCopy(SCENARIO_ID) } returns newContent()
        coEvery { mockDataSource.addCompleteScenario(capture(insertedContent), any()) } returns SCENARIO_ID + 1

        assertTrue(repository.addScenarioCopy(SCENARIO_ID, COPY_NAME))
        assertEquals(COPY_NAME, insertedContent.captured.scenario.name)
    }

    @Test
    fun addScenarioCopy_byId_insertionError() = runTest {
        coEvery { mockDataSource.getScenarioContentCopy(SCENARIO_ID) } returns newContent()
        coEvery { mockDataSource.addCompleteScenario(any(), any()) } returns null

        assertFalse(repository.addScenarioCopy(SCENARIO_ID, COPY_NAME))
    }

    @Test
    fun addScenarioCopy_byId_unknownScenario() = runTest {
        coEvery { mockDataSource.getScenarioContentCopy(SCENARIO_ID) } returns null

        assertFalse(repository.addScenarioCopy(SCENARIO_ID, COPY_NAME))
        coVerify(exactly = 0) { mockDataSource.addCompleteScenario(any(), any()) }
    }

    @Test
    fun renameScenario() = runTest {
        repository.renameScenario(SCENARIO_ID, COPY_NAME)

        coVerify(exactly = 1) { mockDataSource.renameScenario(SCENARIO_ID, COPY_NAME) }
    }

    @Test
    fun legacyConditionsCount() = runTest {
        legacyConditionsFlow.value = listOf(newLegacyCondition(id = 1), newLegacyCondition(id = 2))

        assertEquals(2, repository.legacyConditionsCount.first())
    }

    @Test
    fun migrateLegacyImageConditions() = runTest {
        val legacy = newLegacyCondition(id = 1, path = LEGACY_PATH)
        val sameBitmap = newLegacyCondition(id = 2, path = LEGACY_PATH)
        val alreadyMigrated = newLegacyCondition(id = 3, path = "$LEGACY_PATH.png")
        coEvery { mockDataSource.getLegacyImageConditions() } returns listOf(legacy, sameBitmap, alreadyMigrated)
        coEvery {
            mockBitmapRepository.migrateImageConditionBitmap(LEGACY_PATH, legacy.width, legacy.height)
        } returns MIGRATED_PATH

        assertTrue(repository.migrateLegacyImageConditions())

        coVerify(exactly = 1) { mockBitmapRepository.migrateImageConditionBitmap(any(), any(), any()) }
        coVerify(exactly = 1) { mockDataSource.updateLegacyImageConditionPath(legacy.id, MIGRATED_PATH) }
        coVerify(exactly = 1) { mockDataSource.updateLegacyImageConditionPath(sameBitmap.id, MIGRATED_PATH) }
        coVerify(exactly = 0) { mockDataSource.updateLegacyImageConditionPath(alreadyMigrated.id, any()) }
    }

    @Test
    fun migrateLegacyImageConditions_bitmapError() = runTest {
        coEvery { mockDataSource.getLegacyImageConditions() } returns listOf(newLegacyCondition(id = 1))
        coEvery { mockBitmapRepository.migrateImageConditionBitmap(any(), any(), any()) } returns null

        assertFalse(repository.migrateLegacyImageConditions())
        coVerify(exactly = 0) { mockDataSource.updateLegacyImageConditionPath(any(), any()) }
    }

    private fun mockRemovedConditionsOnDelete(removedPaths: List<String>) {
        val onRemoved = slot<suspend (List<String>) -> Unit>()
        coEvery { mockDataSource.deleteScenario(any(), capture(onRemoved)) } coAnswers {
            onRemoved.captured(removedPaths)
        }
    }

    private fun newScenario(): Scenario =
        Scenario(
            id = Identifier(databaseId = SCENARIO_ID),
            name = "Scenario",
            detectionQuality = 1200,
        )

    private fun newContent(): ScenarioContent =
        ScenarioContent(
            scenario = newScenario(),
            eventGroups = emptyList(),
            counters = emptyList(),
        )

    private fun newLegacyCondition(id: Long, path: String = LEGACY_PATH): LegacyImageCondition =
        LegacyImageCondition(
            id = id,
            name = "Condition $id",
            path = path,
            width = 40,
            height = 20,
        )
}

private const val SCENARIO_ID = 42L
private const val COPY_NAME = "Copy"
private const val PATH_STILL_USED = "Condition_1.png"
private const val PATH_UNUSED = "Condition_2.png"
private const val LEGACY_PATH = "Condition_3"
private const val MIGRATED_PATH = "Condition_3.png"
