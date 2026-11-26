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

import android.content.Intent
import android.util.Log

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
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

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class QSTileRepository @Inject internal constructor(
    @param:Dispatcher(IO) ioDispatcher: CoroutineDispatcher,
    private val appComponentsProvider: AppComponentsProvider,
    private val bindingsDataSource: TileBindingsDataSource,
    private val smartRepository: SmartRepository,
    private val smartProcessingRepository: SmartProcessingRepository,
    private val dumbRepository: IDumbRepository,
    private val dumbEngine: DumbEngine,
    private val tutorialRepository: TutorialRepository,
) {

    private val coroutineScope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private var qsTileActionHandler: QSTileActionHandler? = null

    /** The number of tile slots, declared by the tile services registered in [AppComponentsProvider]. */
    val slotCount: Int
        get() = appComponentsProvider.tileServiceComponentNames.size

    /** The bound slots, sorted by slot. Bindings of a slot above [slotCount] are ignored. */
    val tileBindings: Flow<List<TileBinding>> = bindingsDataSource.bindings
        .map { bindings -> bindings.filter { it.slot in 1..slotCount } }
        .distinctUntilChanged()

    private val loadedScenario: Flow<LoadedScenario?> =
        combine(smartProcessingRepository.scenarioId, dumbEngine.dumbScenario) { smartId, dumbScenario ->
            when {
                smartId != null -> LoadedScenario(smartId.databaseId, isSmart = true)
                dumbScenario != null -> LoadedScenario(dumbScenario.getDatabaseId(), isSmart = false)
                else -> null
            }
        }.distinctUntilChanged()

    private val isTutorialStarted: Flow<Boolean> = tutorialRepository.tutorialState
        .map { it is TutorialState.Started }
        .distinctUntilChanged()

    private val slotStates: MutableMap<Int, StateFlow<TileSlotState>> = mutableMapOf()

    /**
     * Bind a scenario to a slot. The previous binding of this slot is replaced, and any other slot bound to the same
     * scenario is unbound: a scenario has at most one tile.
     */
    suspend fun bindTile(binding: TileBinding) {
        if (binding.slot !in 1..slotCount) {
            Log.w(TAG, "Can't bind slot ${binding.slot}, slot count is $slotCount")
            return
        }

        bindingsDataSource.bind(binding)
    }

    suspend fun unbindTile(slot: Int) {
        bindingsDataSource.unbindSlot(slot)
    }

    suspend fun unbindScenarioTile(scenarioId: Long, isSmart: Boolean) {
        bindingsDataSource.unbindScenario(scenarioId, isSmart)
    }

    suspend fun getTileBinding(slot: Int): TileBinding? =
        tileBindings.first().find { it.slot == slot }

    /**
     * The state of a slot, kept up to date as long as the application lives. A slot bound to a scenario that no
     * longer exists is unbound.
     */
    fun slotState(slot: Int): StateFlow<TileSlotState> = synchronized(slotStates) {
        slotStates.getOrPut(slot) {
            createSlotStateFlow(slot).stateIn(coroutineScope, SharingStarted.Eagerly, TileSlotState.Unbound)
        }
    }

    fun setTileActionHandler(actionHandler: QSTileActionHandler) {
        qsTileActionHandler = actionHandler
    }

    fun isAccessibilityServiceStarted(): Boolean =
        qsTileActionHandler?.isRunning() ?: false

    fun startDumbScenario(scenario: DumbScenario, options: ScenarioStartOptions) {
        qsTileActionHandler?.startDumbScenario(scenario, options)
    }

    fun startSmartScenario(resultCode: Int, data: Intent, scenario: Scenario, options: ScenarioStartOptions) {
        qsTileActionHandler?.startSmartScenario(resultCode, data, scenario, options)
    }

    fun stopScenarios() {
        qsTileActionHandler?.stop()
    }

    private fun createSlotStateFlow(slot: Int): Flow<TileSlotState> = tileBindings
        .map { bindings -> bindings.find { it.slot == slot } }
        .distinctUntilChanged()
        .flatMapLatest { binding ->
            if (binding == null) return@flatMapLatest flowOf(TileSlotState.Unbound)

            combine(
                binding.scenarioNameFlow(),
                loadedScenario,
                isTutorialStarted,
            ) { scenarioName, loaded, isTutorialStarted ->
                if (scenarioName == null) {
                    onBoundScenarioMissing(binding)
                    return@combine TileSlotState.Unbound
                }

                when {
                    isTutorialStarted ->
                        TileSlotState.Unavailable(scenarioName, UnavailableReason.TUTORIAL_RUNNING)
                    loaded == null ->
                        TileSlotState.Ready(scenarioName)
                    loaded.id == binding.scenarioId && loaded.isSmart == binding.isSmart ->
                        TileSlotState.Running(scenarioName)
                    else ->
                        TileSlotState.Unavailable(scenarioName, UnavailableReason.OTHER_SCENARIO_RUNNING)
                }
            }
        }
        .distinctUntilChanged()

    private fun TileBinding.scenarioNameFlow(): Flow<String?> =
        if (isSmart) smartRepository.getScenarioFlow(scenarioId).map { it?.name }
        else dumbRepository.getDumbScenarioFlow(scenarioId).map { it?.name }

    private fun onBoundScenarioMissing(binding: TileBinding) {
        Log.w(TAG, "Scenario of slot ${binding.slot} no longer exists, unbind it")
        // Launched apart: the write updates the bindings, which cancels the flow that detected the missing scenario.
        coroutineScope.launch {
            bindingsDataSource.unbindScenario(binding.scenarioId, binding.isSmart)
        }
    }

    private data class LoadedScenario(val id: Long, val isSmart: Boolean)
}

private const val TAG = "QSTileRepository"
