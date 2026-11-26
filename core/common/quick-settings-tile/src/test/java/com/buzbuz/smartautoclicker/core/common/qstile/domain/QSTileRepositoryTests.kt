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
package com.buzbuz.smartautoclicker.core.common.qstile.domain

import android.content.ComponentName
import android.content.Intent
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.ScenarioStartOptions
import com.buzbuz.smartautoclicker.core.common.qstile.data.TileBindingsDataSource
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileSlotState
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileSlotState.UnavailableReason
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.dumb.engine.DumbEngine
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class QSTileRepositoryTests {

    private val storedBindingsFlow = MutableStateFlow<List<TileBinding>>(emptyList())
    private var tileServices: List<ComponentName> = tileServices(count = 4)

    private val smartScenarioFlows = mutableMapOf<Long, MutableStateFlow<Scenario?>>()
    private val dumbScenarioFlows = mutableMapOf<Long, MutableStateFlow<DumbScenario?>>()
    private val loadedSmartScenarioIdFlow = MutableStateFlow<Identifier?>(null)
    private val loadedDumbScenarioFlow = MutableStateFlow<DumbScenario?>(null)
    private val tutorialStateFlow = MutableStateFlow<TutorialState>(TutorialState.Stopped)

    private val mockAppComponentsProvider: AppComponentsProvider = mockk()
    private val mockDataSource: TileBindingsDataSource = mockk(relaxed = true)
    private val mockSmartRepository: SmartRepository = mockk()
    private val mockSmartProcessingRepository: SmartProcessingRepository = mockk()
    private val mockDumbRepository: IDumbRepository = mockk()
    private val mockDumbEngine: DumbEngine = mockk()
    private val mockTutorialRepository: TutorialRepository = mockk()

    private lateinit var repository: QSTileRepository

    @Before
    fun setUp() {
        every { mockAppComponentsProvider.tileServiceComponentNames } answers { tileServices }
        every { mockDataSource.bindings } returns storedBindingsFlow
        every { mockSmartRepository.getScenarioFlow(any()) } answers { smartScenarioFlow(firstArg()) }
        every { mockDumbRepository.getDumbScenarioFlow(any()) } answers { dumbScenarioFlow(firstArg()) }
        every { mockSmartProcessingRepository.scenarioId } returns loadedSmartScenarioIdFlow
        every { mockDumbEngine.dumbScenario } returns loadedDumbScenarioFlow
        every { mockTutorialRepository.tutorialState } returns tutorialStateFlow

        repository = QSTileRepository(
            ioDispatcher = UnconfinedTestDispatcher(),
            appComponentsProvider = mockAppComponentsProvider,
            bindingsDataSource = mockDataSource,
            smartRepository = mockSmartRepository,
            smartProcessingRepository = mockSmartProcessingRepository,
            dumbRepository = mockDumbRepository,
            dumbEngine = mockDumbEngine,
            tutorialRepository = mockTutorialRepository,
        )
    }

    @Test
    fun `slot count is the number of registered tile services`() {
        assertEquals(4, repository.slotCount)

        tileServices = emptyList()
        assertEquals(0, repository.slotCount)
    }

    @Test
    fun `tile bindings are the stored bindings`() = runTest {
        val bindings = listOf(binding(slot = 1, scenarioId = 10), binding(slot = 4, scenarioId = 40))
        storedBindingsFlow.value = bindings

        assertEquals(bindings, repository.tileBindings.first())
    }

    @Test
    fun `tile bindings above the slot count are ignored`() = runTest {
        tileServices = tileServices(count = 2)
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10), binding(slot = 3, scenarioId = 30))

        assertEquals(listOf(binding(slot = 1, scenarioId = 10)), repository.tileBindings.first())
    }

    @Test
    fun `no tile bindings without registered tile services`() = runTest {
        tileServices = emptyList()
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))

        assertTrue(repository.tileBindings.first().isEmpty())
    }

    @Test
    fun `bind tile stores the binding`() = runTest {
        val binding = binding(slot = 4, scenarioId = 10)

        repository.bindTile(binding)

        coVerify(exactly = 1) { mockDataSource.bind(binding) }
    }

    @Test
    fun `bind tile out of the slot range is ignored`() = runTest {
        repository.bindTile(binding(slot = 0, scenarioId = 10))
        repository.bindTile(binding(slot = 5, scenarioId = 10))

        coVerify(exactly = 0) { mockDataSource.bind(any()) }
    }

    @Test
    fun `unbind tile unbinds the slot`() = runTest {
        repository.unbindTile(2)

        coVerify(exactly = 1) { mockDataSource.unbindSlot(2) }
    }

    @Test
    fun `unbind scenario tile unbinds the scenario`() = runTest {
        repository.unbindScenarioTile(scenarioId = 10, isSmart = true)

        coVerify(exactly = 1) { mockDataSource.unbindScenario(10, true) }
    }

    @Test
    fun `actions without handler do nothing`() {
        assertFalse(repository.isAccessibilityServiceStarted())

        repository.startDumbScenario(mockk(), ScenarioStartOptions())
        repository.stopScenarios()
    }

    @Test
    fun `actions are forwarded to the handler`() {
        val handler: QSTileActionHandler = mockk(relaxed = true)
        val dumbScenario: DumbScenario = mockk()
        val smartScenario: Scenario = mockk()
        val intent = Intent()
        val options = ScenarioStartOptions(autoStart = true, hideOverlay = true)
        every { handler.isRunning() } returns true
        repository.setTileActionHandler(handler)

        assertTrue(repository.isAccessibilityServiceStarted())
        repository.startDumbScenario(dumbScenario, options)
        repository.startSmartScenario(1, intent, smartScenario, options)
        repository.stopScenarios()

        verify(exactly = 1) { handler.startDumbScenario(dumbScenario, options) }
        verify(exactly = 1) { handler.startSmartScenario(1, intent, smartScenario, options) }
        verify(exactly = 1) { handler.stop() }
    }

    @Test
    fun `get tile binding returns the binding of the slot`() = runTest {
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10), binding(slot = 2, scenarioId = 20))

        assertEquals(binding(slot = 2, scenarioId = 20), repository.getTileBinding(2))
        assertNull(repository.getTileBinding(3))
    }

    @Test
    fun `slot state is the same flow for a slot`() {
        assertSame(repository.slotState(1), repository.slotState(1))
    }

    @Test
    fun `slot state is unbound without binding`() {
        storedBindingsFlow.value = listOf(binding(slot = 2, scenarioId = 10))

        assertEquals(TileSlotState.Unbound, repository.slotState(1).value)
    }

    @Test
    fun `slot state is unbound above the slot count`() {
        tileServices = tileServices(count = 2)
        smartScenarioFlow(10).value = smartScenario("Smart")
        storedBindingsFlow.value = listOf(binding(slot = 3, scenarioId = 10))

        assertEquals(TileSlotState.Unbound, repository.slotState(3).value)
    }

    @Test
    fun `slot state is ready when nothing is loaded`() {
        smartScenarioFlow(10).value = smartScenario("Smart")
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))

        assertEquals(TileSlotState.Ready("Smart"), repository.slotState(1).value)
    }

    @Test
    fun `slot state is running when its smart scenario is loaded`() {
        smartScenarioFlow(10).value = smartScenario("Smart")
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))
        val state = repository.slotState(1)

        loadedSmartScenarioIdFlow.value = Identifier(databaseId = 10)

        assertEquals(TileSlotState.Running("Smart"), state.value)
    }

    @Test
    fun `slot state is running when its dumb scenario is loaded`() {
        dumbScenarioFlow(10).value = dumbScenario(10, "Dumb")
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10, isSmart = false))
        val state = repository.slotState(1)

        loadedDumbScenarioFlow.value = dumbScenario(10, "Dumb")

        assertEquals(TileSlotState.Running("Dumb"), state.value)
    }

    @Test
    fun `slot state is unavailable when another scenario is loaded`() {
        smartScenarioFlow(10).value = smartScenario("Smart")
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))
        val state = repository.slotState(1)

        loadedSmartScenarioIdFlow.value = Identifier(databaseId = 11)

        assertEquals(TileSlotState.Unavailable("Smart", UnavailableReason.OTHER_SCENARIO_RUNNING), state.value)
    }

    @Test
    fun `slot state is unavailable when a dumb scenario with the same id is loaded`() {
        smartScenarioFlow(10).value = smartScenario("Smart")
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))
        val state = repository.slotState(1)

        loadedDumbScenarioFlow.value = dumbScenario(10, "Dumb")

        assertEquals(TileSlotState.Unavailable("Smart", UnavailableReason.OTHER_SCENARIO_RUNNING), state.value)
    }

    @Test
    fun `slot state is unavailable while the tutorial is started`() {
        smartScenarioFlow(10).value = smartScenario("Smart")
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))
        val state = repository.slotState(1)

        tutorialStateFlow.value = TutorialState.Started(
            tutorial = mockk(),
            isCompleted = false,
            isCurrentStepStarted = true,
            currentStep = null,
        )
        loadedSmartScenarioIdFlow.value = Identifier(databaseId = 99)

        assertEquals(TileSlotState.Unavailable("Smart", UnavailableReason.TUTORIAL_RUNNING), state.value)

        tutorialStateFlow.value = TutorialState.Stopped
        loadedSmartScenarioIdFlow.value = null

        assertEquals(TileSlotState.Ready("Smart"), state.value)
    }

    @Test
    fun `slot state follows the scenario name`() {
        smartScenarioFlow(10).value = smartScenario("Smart")
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))
        val state = repository.slotState(1)

        smartScenarioFlow(10).value = smartScenario("Renamed")

        assertEquals(TileSlotState.Ready("Renamed"), state.value)
    }

    @Test
    fun `slot state follows the binding`() {
        smartScenarioFlow(10).value = smartScenario("First")
        dumbScenarioFlow(20).value = dumbScenario(20, "Second")
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))
        val state = repository.slotState(1)

        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 20, isSmart = false))
        assertEquals(TileSlotState.Ready("Second"), state.value)

        storedBindingsFlow.value = emptyList()
        assertEquals(TileSlotState.Unbound, state.value)
    }

    @Test
    fun `slot bound to a missing scenario is unbound`() {
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))

        assertEquals(TileSlotState.Unbound, repository.slotState(1).value)
        coVerify(exactly = 1) { mockDataSource.unbindScenario(10, true) }
    }

    @Test
    fun `slot is unbound when its scenario is deleted`() {
        smartScenarioFlow(10).value = smartScenario("Smart")
        storedBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 10))
        val state = repository.slotState(1)
        coVerify(exactly = 0) { mockDataSource.unbindScenario(any(), any()) }

        smartScenarioFlow(10).value = null

        assertEquals(TileSlotState.Unbound, state.value)
        coVerify(exactly = 1) { mockDataSource.unbindScenario(10, true) }
    }

    private fun smartScenarioFlow(id: Long): MutableStateFlow<Scenario?> =
        smartScenarioFlows.getOrPut(id) { MutableStateFlow(null) }

    private fun dumbScenarioFlow(id: Long): MutableStateFlow<DumbScenario?> =
        dumbScenarioFlows.getOrPut(id) { MutableStateFlow(null) }

    private fun smartScenario(scenarioName: String): Scenario =
        mockk { every { name } returns scenarioName }

    private fun dumbScenario(id: Long, scenarioName: String): DumbScenario =
        mockk {
            every { name } returns scenarioName
            every { getDatabaseId() } returns id
        }

    private fun tileServices(count: Int): List<ComponentName> =
        (1..count).map { ComponentName("com.test", "com.test.Tile$it") }

    private fun binding(slot: Int, scenarioId: Long, isSmart: Boolean = true): TileBinding =
        TileBinding(slot = slot, scenarioId = scenarioId, isSmart = isSmart, autoStart = false, hideOverlay = false)
}
