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
package com.buzbuz.smartautoclicker.core.common.qstile

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileSlotState
import com.buzbuz.smartautoclicker.core.common.qstile.ui.BaseQSTileService

import io.mockk.clearMocks
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkObject
import io.mockk.verify

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher

import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class QSTileComponentsSyncTests {

    private val tileServices: List<ComponentName> = (1..SLOT_COUNT).map { ComponentName("com.test", "com.test.Tile$it") }
    private val componentStates: MutableMap<ComponentName, Int> = mutableMapOf()

    private val testScheduler = TestCoroutineScheduler()

    private val tileBindingsFlow = MutableStateFlow<List<TileBinding>>(emptyList())
    private val slotStateFlows = (1..SLOT_COUNT).associateWith { MutableStateFlow<TileSlotState>(TileSlotState.Unbound) }

    private val mockPackageManager: PackageManager = mockk()
    private val mockContext: Context = mockk()
    private val mockAppComponentsProvider: AppComponentsProvider = mockk()
    private val mockQSTileRepository: QSTileRepository = mockk()

    private lateinit var componentsSync: QSTileComponentsSync

    @Before
    fun setUp() {
        mockkObject(BaseQSTileService.Companion)
        every { BaseQSTileService.requestTileUpdate(any(), any()) } just runs

        every { mockContext.packageManager } returns mockPackageManager
        every { mockPackageManager.getComponentEnabledSetting(any()) } answers {
            componentStates[firstArg()] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        }
        every { mockPackageManager.setComponentEnabledSetting(any(), any(), any()) } answers {
            componentStates[firstArg()] = secondArg()
        }

        every { mockAppComponentsProvider.tileServiceComponentNames } returns tileServices
        every { mockQSTileRepository.tileBindings } returns tileBindingsFlow
        every { mockQSTileRepository.slotState(any()) } answers { slotStateFlows.getValue(firstArg()) }

        componentsSync = QSTileComponentsSync(
            context = mockContext,
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
            appComponentsProvider = mockAppComponentsProvider,
            qsTileRepository = mockQSTileRepository,
        )
    }

    @After
    fun tearDown() {
        unmockkObject(BaseQSTileService.Companion)
    }

    @Test
    fun `nothing changes without bindings`() {
        componentsSync.start()

        verify(exactly = 0) { mockPackageManager.setComponentEnabledSetting(any(), any(), any()) }
        verify(exactly = 0) { BaseQSTileService.requestTileUpdate(any(), any()) }
    }

    @Test
    fun `bound slots are enabled at start`() {
        tileBindingsFlow.value = listOf(binding(slot = 2), binding(slot = 4))

        componentsSync.start()

        verifyEnabledSetting(slot = 2, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        verifyEnabledSetting(slot = 4, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        verify(exactly = 2) { mockPackageManager.setComponentEnabledSetting(any(), any(), any()) }
    }

    @Test
    fun `components already in the right state are not changed`() {
        componentStates[tileServices[0]] = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        componentStates[tileServices[1]] = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        tileBindingsFlow.value = listOf(binding(slot = 1))

        componentsSync.start()

        verify(exactly = 0) { mockPackageManager.setComponentEnabledSetting(any(), any(), any()) }
    }

    @Test
    fun `enabled component of an unbound slot is disabled at start`() {
        componentStates[tileServices[2]] = PackageManager.COMPONENT_ENABLED_STATE_ENABLED

        componentsSync.start()
        testScheduler.advanceUntilIdle()

        verifyEnabledSetting(slot = 3, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
    }

    @Test
    fun `slot component follows its binding`() {
        componentsSync.start()

        tileBindingsFlow.value = listOf(binding(slot = 1))
        verifyEnabledSetting(slot = 1, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        testScheduler.advanceUntilIdle()

        tileBindingsFlow.value = emptyList()
        testScheduler.advanceUntilIdle()
        verifyEnabledSetting(slot = 1, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
    }

    @Test
    fun `unbound tile is updated before its component is disabled`() {
        tileBindingsFlow.value = listOf(binding(slot = 1))
        componentsSync.start()
        testScheduler.advanceUntilIdle()
        clearMocks(mockPackageManager, answers = false)
        clearMocks(BaseQSTileService.Companion, answers = false)

        tileBindingsFlow.value = emptyList()

        verify(exactly = 1) { BaseQSTileService.requestTileUpdate(mockContext, tileServices[0]) }
        testScheduler.advanceTimeBy(COMPONENT_UNBOUND_UPDATE_DELAY.inWholeMilliseconds - 1)
        verify(exactly = 0) { mockPackageManager.setComponentEnabledSetting(any(), any(), any()) }

        testScheduler.advanceTimeBy(2)
        verifyEnabledSetting(slot = 1, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        verify(exactly = 1) { BaseQSTileService.requestTileUpdate(any(), any()) }
    }

    @Test
    fun `rebinding a bound slot doesn't change its component`() {
        tileBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 1))
        componentsSync.start()
        clearMocks(mockPackageManager, answers = false)

        tileBindingsFlow.value = listOf(binding(slot = 1, scenarioId = 2))

        verify(exactly = 0) { mockPackageManager.setComponentEnabledSetting(any(), any(), any()) }
    }

    @Test
    fun `tile update waits for SystemUI once the component is enabled`() {
        tileBindingsFlow.value = listOf(binding(slot = 1))
        componentsSync.start()

        testScheduler.advanceTimeBy(COMPONENT_ENABLED_SETTLE_DELAY.inWholeMilliseconds - 1)
        verify(exactly = 0) { BaseQSTileService.requestTileUpdate(any(), any()) }

        testScheduler.advanceTimeBy(2)
        verify(exactly = 1) { BaseQSTileService.requestTileUpdate(mockContext, tileServices[0]) }
    }

    @Test
    fun `tile update is requested right away when the component is already enabled`() {
        componentStates[tileServices[0]] = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        tileBindingsFlow.value = listOf(binding(slot = 1))

        componentsSync.start()

        verify(exactly = 1) { BaseQSTileService.requestTileUpdate(mockContext, tileServices[0]) }
    }

    @Test
    fun `tile update is requested on each state change of a bound slot`() {
        tileBindingsFlow.value = listOf(binding(slot = 1))
        componentsSync.start()
        testScheduler.advanceUntilIdle()
        verify(exactly = 1) { BaseQSTileService.requestTileUpdate(mockContext, tileServices[0]) }

        slotStateFlows.getValue(1).value = TileSlotState.Ready("Scenario")
        slotStateFlows.getValue(1).value = TileSlotState.Running("Scenario")

        verify(exactly = 3) { BaseQSTileService.requestTileUpdate(mockContext, tileServices[0]) }
    }

    @Test
    fun `tile update is not requested for an unbound slot`() {
        componentsSync.start()

        slotStateFlows.getValue(1).value = TileSlotState.Ready("Scenario")

        verify(exactly = 0) { BaseQSTileService.requestTileUpdate(any(), any()) }
    }

    @Test
    fun `start twice syncs once`() {
        tileBindingsFlow.value = listOf(binding(slot = 1))

        componentsSync.start()
        componentsSync.start()
        testScheduler.advanceUntilIdle()

        verify(exactly = 1) { mockPackageManager.setComponentEnabledSetting(any(), any(), any()) }
        verify(exactly = 1) { BaseQSTileService.requestTileUpdate(any(), any()) }
    }

    private fun verifyEnabledSetting(slot: Int, state: Int) {
        verify { mockPackageManager.setComponentEnabledSetting(tileServices[slot - 1], state, PackageManager.DONT_KILL_APP) }
    }

    private fun binding(slot: Int, scenarioId: Long = slot.toLong()): TileBinding =
        TileBinding(slot = slot, scenarioId = scenarioId, isSmart = true, autoStart = false, hideOverlay = false)
}

private const val SLOT_COUNT = 4
