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
import com.buzbuz.smartautoclicker.core.common.qstile.data.TileBindingsDataSource
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class QSTileRepositoryTests {

    private val storedBindingsFlow = MutableStateFlow<List<TileBinding>>(emptyList())
    private var tileServices: List<ComponentName> = tileServices(count = 4)

    private val mockAppComponentsProvider: AppComponentsProvider = mockk()
    private val mockDataSource: TileBindingsDataSource = mockk(relaxed = true)

    private lateinit var repository: QSTileRepository

    @Before
    fun setUp() {
        every { mockAppComponentsProvider.tileServiceComponentNames } answers { tileServices }
        every { mockDataSource.bindings } returns storedBindingsFlow

        repository = QSTileRepository(mockAppComponentsProvider, mockDataSource)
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

        repository.startDumbScenario(mockk())
        repository.stopScenarios()
    }

    @Test
    fun `actions are forwarded to the handler`() {
        val handler: QSTileActionHandler = mockk(relaxed = true)
        val dumbScenario: DumbScenario = mockk()
        val smartScenario: Scenario = mockk()
        val intent = Intent()
        every { handler.isRunning() } returns true
        repository.setTileActionHandler(handler)

        assertTrue(repository.isAccessibilityServiceStarted())
        repository.startDumbScenario(dumbScenario)
        repository.startSmartScenario(1, intent, smartScenario)
        repository.stopScenarios()

        verify(exactly = 1) { handler.startDumbScenario(dumbScenario) }
        verify(exactly = 1) { handler.startSmartScenario(1, intent, smartScenario) }
        verify(exactly = 1) { handler.stop() }
    }

    private fun tileServices(count: Int): List<ComponentName> =
        (1..count).map { ComponentName("com.test", "com.test.Tile$it") }

    private fun binding(slot: Int, scenarioId: Long): TileBinding =
        TileBinding(slot = slot, scenarioId = scenarioId, isSmart = true, autoStart = false, hideOverlay = false)
}
