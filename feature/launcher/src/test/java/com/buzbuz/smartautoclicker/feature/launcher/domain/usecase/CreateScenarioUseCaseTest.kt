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

import android.app.Application
import android.content.Context
import android.graphics.Point
import android.os.Build

import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.base.identifier.DATABASE_ID_INSERTION
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.processing.domain.DETECTION_QUALITY_MIN
import com.buzbuz.smartautoclicker.core.ui.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.creation.ScenarioType

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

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
class CreateScenarioUseCaseTest {

    private companion object {
        const val SMART_SCENARIO_DB_ID = 42L
    }

    private val testDispatcher = UnconfinedTestDispatcher()
    private val context: Context = ApplicationProvider.getApplicationContext()

    private val mockSmartRepository: SmartRepository = mockk()
    private val mockDumbRepository: IDumbRepository = mockk()
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()

    private val addedSmartScenario = slot<Scenario>()
    private val addedDumbScenario = slot<DumbScenario>()
    private val updatedSmartScenario = slot<Scenario>()
    private val updatedEventGroups = slot<List<EventGroup>>()
    private val updatedCounters = slot<List<Counter>>()

    private lateinit var useCase: CreateScenarioUseCase

    @Before
    fun setUp() {
        coEvery { mockSmartRepository.addScenario(capture(addedSmartScenario)) } returns SMART_SCENARIO_DB_ID
        coEvery {
            mockSmartRepository.updateScenario(
                capture(updatedSmartScenario),
                capture(updatedEventGroups),
                capture(updatedCounters),
            )
        } returns true
        coEvery { mockDumbRepository.addDumbScenario(capture(addedDumbScenario)) } just runs
        mockDisplaySize(Point(1080, 2400))

        useCase =
            CreateScenarioUseCase(testDispatcher, mockSmartRepository, mockDumbRepository, mockDisplayConfigManager)
    }

    @Test
    fun `dumb scenario is created with the default values`() = runTest(testDispatcher) {
        useCase(context, "Dumb", ScenarioType.DUMB)

        coVerify(exactly = 0) { mockSmartRepository.addScenario(any()) }
        coVerify(exactly = 0) { mockSmartRepository.updateScenario(any(), any(), any()) }
        with(addedDumbScenario.captured) {
            assertEquals(DATABASE_ID_INSERTION, id.databaseId)
            assertEquals("Dumb", name)
            assertTrue(dumbActions.isEmpty())
            assertEquals(1, repeatCount)
            assertFalse(isRepeatInfinite)
            assertEquals(1, maxDurationMin)
            assertTrue(isDurationInfinite)
            assertFalse(randomize)
        }
    }

    @Test
    fun `smart scenario is created with the default values`() = runTest(testDispatcher) {
        useCase(context, "Smart", ScenarioType.SMART)

        coVerify(exactly = 0) { mockDumbRepository.addDumbScenario(any()) }
        with(addedSmartScenario.captured) {
            assertEquals(DATABASE_ID_INSERTION, id.databaseId)
            assertEquals("Smart", name)
            assertFalse(randomize)
        }
    }

    @Test
    fun `smart scenario is added before being updated with its default group`() = runTest(testDispatcher) {
        useCase(context, "Smart", ScenarioType.SMART)

        coVerifyOrder {
            mockSmartRepository.addScenario(any())
            mockSmartRepository.updateScenario(any(), any(), any())
        }
    }

    @Test
    fun `smart scenario update uses the inserted database id`() = runTest(testDispatcher) {
        useCase(context, "Smart", ScenarioType.SMART)

        assertEquals(Identifier(databaseId = SMART_SCENARIO_DB_ID), updatedSmartScenario.captured.id)
        assertEquals(
            addedSmartScenario.captured.copy(id = Identifier(databaseId = SMART_SCENARIO_DB_ID)),
            updatedSmartScenario.captured,
        )
    }

    @Test
    fun `smart scenario is created with a single empty default group`() = runTest(testDispatcher) {
        useCase(context, "Smart", ScenarioType.SMART)

        assertEquals(1, updatedEventGroups.captured.size)
        with(updatedEventGroups.captured.first()) {
            assertEquals(DATABASE_ID_INSERTION, id.databaseId)
            assertEquals(Identifier(databaseId = SMART_SCENARIO_DB_ID), scenarioId)
            assertEquals(context.getString(R.string.default_event_group_name), name)
            assertTrue(enabledOnStart)
            assertEquals(0, priority)
            assertTrue(events.isEmpty())
        }
    }

    @Test
    fun `smart scenario is created without counters`() = runTest(testDispatcher) {
        useCase(context, "Smart", ScenarioType.SMART)

        assertTrue(updatedCounters.captured.isEmpty())
    }

    @Test
    fun `smart scenario detection quality depends on the biggest screen side`() = runTest(testDispatcher) {
        mockDisplaySize(Point(2400, 1080))

        useCase(context, "Smart", ScenarioType.SMART)

        // floor(2400 / 2.05)
        assertEquals(1170, addedSmartScenario.captured.detectionQuality)
    }

    @Test
    fun `smart scenario detection quality is not below the minimum`() = runTest(testDispatcher) {
        mockDisplaySize(Point(320, 480))

        useCase(context, "Smart", ScenarioType.SMART)

        assertEquals(DETECTION_QUALITY_MIN.toInt(), addedSmartScenario.captured.detectionQuality)
    }

    private fun mockDisplaySize(size: Point) {
        every { mockDisplayConfigManager.displayConfig } returns mockk { every { sizePx } returns size }
    }
}
