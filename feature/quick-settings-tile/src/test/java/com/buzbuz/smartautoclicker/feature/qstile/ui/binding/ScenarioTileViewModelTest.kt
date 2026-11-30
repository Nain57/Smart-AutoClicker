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
package com.buzbuz.smartautoclicker.feature.qstile.ui.binding

import android.app.Application
import android.content.ComponentName
import android.os.Build

import androidx.lifecycle.SavedStateHandle

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q], application = Application::class)
class ScenarioTileViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val tileBindingsFlow = MutableStateFlow<List<TileBinding>>(emptyList())
    private val smartScenariosFlow = MutableStateFlow<List<Scenario>>(emptyList())
    private val dumbScenariosFlow = MutableStateFlow<List<DumbScenario>>(emptyList())
    private val tileServices = List(SLOT_COUNT) { index -> ComponentName("com.test", "Tile${index + 1}") }

    private val mockQSTileRepository: QSTileRepository = mockk()
    private val mockAppComponentsProvider: AppComponentsProvider = mockk()
    private val mockSmartRepository: SmartRepository = mockk()
    private val mockDumbRepository: IDumbRepository = mockk()

    private lateinit var viewModel: ScenarioTileViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        every { mockQSTileRepository.slotCount } returns SLOT_COUNT
        every { mockQSTileRepository.tileBindings } returns tileBindingsFlow
        coEvery { mockQSTileRepository.bindTile(any()) } just runs
        coEvery { mockQSTileRepository.unbindScenarioTile(any(), any()) } just runs
        every { mockAppComponentsProvider.tileServiceComponentNames } returns tileServices
        every { mockSmartRepository.scenarios } returns smartScenariosFlow
        every { mockDumbRepository.dumbScenarios } returns dumbScenariosFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState is null until subscribed`() {
        createViewModel()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `initial state lists every slot as free, selects the first one, options off`() = runTest {
        createViewModel()
        collectUiState()

        val state = currentState()
        assertEquals(SCENARIO_NAME, state.scenarioName)
        assertEquals((1..SLOT_COUNT).map { TileSlotItem(slot = it, boundScenarioName = null) }, state.slots)
        assertEquals(1, state.selectedSlot)
        assertFalse(state.autoStart)
        assertFalse(state.hideOverlay)
        assertFalse(state.hideOverlayEnabled)
        assertTrue(state.canBeConfirmed)
        assertFalse(state.deleteVisible)
        assertFalse(state.canBeDeleted)
        assertNull(state.boundTile)
        assertFalse(state.isUnbound)
    }

    @Test
    fun `bound slots show the name of their scenario`() = runTest {
        smartScenariosFlow.value = listOf(smartScenario(id = 1, name = "Smart 1"))
        dumbScenariosFlow.value = listOf(dumbScenario(id = 1, name = "Dumb 1"))
        tileBindingsFlow.value = listOf(
            tileBinding(slot = 1, scenarioId = 1, isSmart = false),
            tileBinding(slot = 3, scenarioId = 1, isSmart = true),
        )
        createViewModel()
        collectUiState()

        assertEquals(
            listOf("Dumb 1", null, "Smart 1", null),
            currentState().slots.map { it.boundScenarioName },
        )
    }

    @Test
    fun `slot bound to a missing scenario is shown as free`() = runTest {
        tileBindingsFlow.value = listOf(tileBinding(slot = 2, scenarioId = 42, isSmart = true))
        createViewModel()
        collectUiState()

        assertNull(currentState().slots[1].boundScenarioName)
    }

    @Test
    fun `default slot is the first free one`() = runTest {
        dumbScenariosFlow.value = listOf(dumbScenario(id = 1), dumbScenario(id = 2))
        tileBindingsFlow.value = listOf(
            tileBinding(slot = 1, scenarioId = 1, isSmart = false),
            tileBinding(slot = 2, scenarioId = 2, isSmart = false),
        )
        createViewModel()
        collectUiState()

        assertEquals(3, currentState().selectedSlot)
    }

    @Test
    fun `no slot is selected by default when all are bound, confirm is disabled`() = runTest {
        dumbScenariosFlow.value = (1L..SLOT_COUNT).map { dumbScenario(id = it) }
        tileBindingsFlow.value = (1..SLOT_COUNT).map { tileBinding(slot = it, scenarioId = it.toLong(), isSmart = false) }
        createViewModel()
        collectUiState()

        val state = currentState()
        assertNull(state.selectedSlot)
        assertFalse(state.canBeConfirmed)
    }

    @Test
    fun `selectSlot selects an occupied slot and enables confirm`() = runTest {
        dumbScenariosFlow.value = (1L..SLOT_COUNT).map { dumbScenario(id = it) }
        tileBindingsFlow.value = (1..SLOT_COUNT).map { tileBinding(slot = it, scenarioId = it.toLong(), isSmart = false) }
        createViewModel()
        collectUiState()

        viewModel.selectSlot(2)

        assertEquals(2, currentState().selectedSlot)
        assertTrue(currentState().canBeConfirmed)
    }

    @Test
    fun `selectSlot ignores a slot outside of the slot count`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.selectSlot(SLOT_COUNT + 1)
        viewModel.selectSlot(0)

        assertEquals(1, currentState().selectedSlot)
    }

    @Test
    fun `selected slot stays when the default one changes`() = runTest {
        createViewModel()
        collectUiState()
        viewModel.selectSlot(1)

        dumbScenariosFlow.value = listOf(dumbScenario(id = 1))
        tileBindingsFlow.value = listOf(tileBinding(slot = 1, scenarioId = 1, isSmart = false))

        assertEquals(1, currentState().selectedSlot)
    }

    @Test
    fun `hide overlay is disabled and ignored without auto-start`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.setHideOverlay(true)

        assertFalse(currentState().hideOverlay)
        assertFalse(currentState().hideOverlayEnabled)
    }

    @Test
    fun `hide overlay is enabled with auto-start`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.setAutoStart(true)
        viewModel.setHideOverlay(true)

        val state = currentState()
        assertTrue(state.autoStart)
        assertTrue(state.hideOverlayEnabled)
        assertTrue(state.hideOverlay)
    }

    @Test
    fun `disabling auto-start unchecks hide overlay`() = runTest {
        createViewModel()
        collectUiState()
        viewModel.setAutoStart(true)
        viewModel.setHideOverlay(true)

        viewModel.setAutoStart(false)
        viewModel.setAutoStart(true)

        assertFalse(currentState().hideOverlay)
    }

    @Test
    fun `confirm binds the scenario with its options and closes with the slot component`() = runTest {
        createViewModel(isSmart = true)
        collectUiState()
        viewModel.selectSlot(3)
        viewModel.setAutoStart(true)
        viewModel.setHideOverlay(true)

        viewModel.confirm()

        coVerify(exactly = 1) {
            mockQSTileRepository.bindTile(
                TileBinding(slot = 3, scenarioId = SCENARIO_ID, isSmart = true, autoStart = true, hideOverlay = true)
            )
        }
        assertEquals(BoundTile(slot = 3, componentName = tileServices[2]), currentState().boundTile)
    }

    @Test
    fun `confirm binds a dumb scenario without options`() = runTest {
        createViewModel(isSmart = false)
        collectUiState()

        viewModel.confirm()

        coVerify(exactly = 1) {
            mockQSTileRepository.bindTile(
                TileBinding(slot = 1, scenarioId = SCENARIO_ID, isSmart = false, autoStart = false, hideOverlay = false)
            )
        }
    }

    @Test
    fun `confirm on an occupied slot rebinds it to the scenario`() = runTest {
        dumbScenariosFlow.value = listOf(dumbScenario(id = 7, name = "Other"))
        tileBindingsFlow.value = listOf(tileBinding(slot = 2, scenarioId = 7, isSmart = false, autoStart = true))
        createViewModel(isSmart = true)
        collectUiState()
        viewModel.selectSlot(2)

        viewModel.confirm()

        coVerify(exactly = 1) {
            mockQSTileRepository.bindTile(
                TileBinding(slot = 2, scenarioId = SCENARIO_ID, isSmart = true, autoStart = false, hideOverlay = false)
            )
        }
    }

    @Test
    fun `confirm without selected slot does nothing`() = runTest {
        dumbScenariosFlow.value = (1L..SLOT_COUNT).map { dumbScenario(id = it) }
        tileBindingsFlow.value = (1..SLOT_COUNT).map { tileBinding(slot = it, scenarioId = it.toLong(), isSmart = false) }
        createViewModel()
        collectUiState()

        viewModel.confirm()

        coVerify(exactly = 0) { mockQSTileRepository.bindTile(any()) }
        assertNull(currentState().boundTile)
    }

    @Test
    fun `scenario can't be bound twice while it is bound`() = runTest {
        val bind = CompletableDeferred<Unit>()
        coEvery { mockQSTileRepository.bindTile(any()) } coAnswers { bind.await() }
        createViewModel()
        collectUiState()

        viewModel.confirm()
        val bindingState = currentState()
        viewModel.confirm()

        assertFalse(bindingState.canBeConfirmed)
        assertNull(bindingState.boundTile)
        coVerify(exactly = 1) { mockQSTileRepository.bindTile(any()) }

        bind.complete(Unit)
        assertEquals(1, currentState().boundTile?.slot)
    }

    @Test
    fun `bound tile without registered component has no component name`() = runTest {
        every { mockAppComponentsProvider.tileServiceComponentNames } returns emptyList()
        createViewModel()
        collectUiState()

        viewModel.confirm()

        assertEquals(BoundTile(slot = 1, componentName = null), currentState().boundTile)
    }

    // region already bound

    @Test
    fun `scenario already bound selects its slot with its options and shows delete`() = runTest {
        smartScenariosFlow.value = listOf(smartScenario(id = SCENARIO_ID))
        tileBindingsFlow.value = listOf(
            tileBinding(slot = 3, scenarioId = SCENARIO_ID, isSmart = true, autoStart = true, hideOverlay = true),
        )
        createViewModel(isSmart = true)
        collectUiState()

        val state = currentState()
        assertEquals(3, state.selectedSlot)
        assertTrue(state.autoStart)
        assertTrue(state.hideOverlay)
        assertTrue(state.deleteVisible)
        assertTrue(state.canBeDeleted)
    }

    @Test
    fun `binding of another scenario with the same id doesn't show delete`() = runTest {
        dumbScenariosFlow.value = listOf(dumbScenario(id = SCENARIO_ID))
        tileBindingsFlow.value = listOf(tileBinding(slot = 1, scenarioId = SCENARIO_ID, isSmart = false))
        createViewModel(isSmart = true)
        collectUiState()

        val state = currentState()
        assertEquals(2, state.selectedSlot)
        assertFalse(state.deleteVisible)
        assertFalse(state.canBeDeleted)
    }

    @Test
    fun `delete stays visible after the binding changes`() = runTest {
        tileBindingsFlow.value = listOf(tileBinding(slot = 1, scenarioId = SCENARIO_ID, isSmart = true))
        createViewModel(isSmart = true)
        collectUiState()

        tileBindingsFlow.value = emptyList()

        assertTrue(currentState().deleteVisible)
    }

    @Test
    fun `delete isn't shown when the scenario gets bound after opening`() = runTest {
        createViewModel(isSmart = true)
        collectUiState()

        tileBindingsFlow.value = listOf(tileBinding(slot = 1, scenarioId = SCENARIO_ID, isSmart = true))

        assertFalse(currentState().deleteVisible)
    }

    @Test
    fun `delete unbinds the scenario tile and closes`() = runTest {
        tileBindingsFlow.value = listOf(tileBinding(slot = 2, scenarioId = SCENARIO_ID, isSmart = false))
        createViewModel(isSmart = false)
        collectUiState()

        viewModel.delete()

        coVerify(exactly = 1) { mockQSTileRepository.unbindScenarioTile(SCENARIO_ID, false) }
        assertTrue(currentState().isUnbound)
        assertNull(currentState().boundTile)
    }

    @Test
    fun `delete without binding on opening does nothing`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.delete()

        coVerify(exactly = 0) { mockQSTileRepository.unbindScenarioTile(any(), any()) }
        assertFalse(currentState().isUnbound)
    }

    @Test
    fun `scenario can't be bound or deleted while it is deleted`() = runTest {
        val unbind = CompletableDeferred<Unit>()
        coEvery { mockQSTileRepository.unbindScenarioTile(any(), any()) } coAnswers { unbind.await() }
        tileBindingsFlow.value = listOf(tileBinding(slot = 1, scenarioId = SCENARIO_ID, isSmart = true))
        createViewModel(isSmart = true)
        collectUiState()

        viewModel.delete()
        val deletingState = currentState()
        viewModel.delete()
        viewModel.confirm()

        assertFalse(deletingState.canBeDeleted)
        assertFalse(deletingState.canBeConfirmed)
        assertTrue(deletingState.deleteVisible)
        assertFalse(deletingState.isUnbound)
        coVerify(exactly = 1) { mockQSTileRepository.unbindScenarioTile(any(), any()) }
        coVerify(exactly = 0) { mockQSTileRepository.bindTile(any()) }

        unbind.complete(Unit)
        assertTrue(currentState().isUnbound)
    }

    @Test
    fun `scenario can't be deleted while it is bound`() = runTest {
        val bind = CompletableDeferred<Unit>()
        coEvery { mockQSTileRepository.bindTile(any()) } coAnswers { bind.await() }
        tileBindingsFlow.value = listOf(tileBinding(slot = 1, scenarioId = SCENARIO_ID, isSmart = true))
        createViewModel(isSmart = true)
        collectUiState()

        viewModel.confirm()
        viewModel.delete()

        assertFalse(currentState().canBeDeleted)
        coVerify(exactly = 0) { mockQSTileRepository.unbindScenarioTile(any(), any()) }
        bind.complete(Unit)
    }

    // endregion

    private fun createViewModel(isSmart: Boolean = true) {
        viewModel = ScenarioTileViewModel(
            savedStateHandle = SavedStateHandle(
                mapOf(
                    "scenarioId" to SCENARIO_ID,
                    "isSmart" to isSmart,
                    "scenarioName" to SCENARIO_NAME,
                )
            ),
            qsTileRepository = mockQSTileRepository,
            appComponentsProvider = mockAppComponentsProvider,
            smartRepository = mockSmartRepository,
            dumbRepository = mockDumbRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    private fun currentState(): ScenarioTileUiState =
        requireNotNull(viewModel.uiState.value)

    private fun smartScenario(id: Long, name: String = "Smart $id"): Scenario =
        Scenario(id = Identifier(databaseId = id), name = name, detectionQuality = 1200)

    private fun dumbScenario(id: Long, name: String = "Dumb $id"): DumbScenario =
        DumbScenario(
            id = Identifier(databaseId = id),
            name = name,
            repeatCount = 1,
            isRepeatInfinite = false,
            maxDurationMin = 1,
            isDurationInfinite = true,
            randomize = false,
        )

    private fun tileBinding(
        slot: Int,
        scenarioId: Long,
        isSmart: Boolean,
        autoStart: Boolean = false,
        hideOverlay: Boolean = false,
    ): TileBinding =
        TileBinding(slot, scenarioId, isSmart, autoStart, hideOverlay)
}

private const val SLOT_COUNT = 4
private const val SCENARIO_ID = 42L
private const val SCENARIO_NAME = "Scenario name"
