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
import com.buzbuz.smartautoclicker.core.common.qstile.data.TileBindingsDataSource
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QSTileRepository @Inject internal constructor(
    private val appComponentsProvider: AppComponentsProvider,
    private val bindingsDataSource: TileBindingsDataSource,
) {

    private var qsTileActionHandler: QSTileActionHandler? = null

    /** The number of tile slots, declared by the tile services registered in [AppComponentsProvider]. */
    val slotCount: Int
        get() = appComponentsProvider.tileServiceComponentNames.size

    /** The bound slots, sorted by slot. Bindings of a slot above [slotCount] are ignored. */
    val tileBindings: Flow<List<TileBinding>> = bindingsDataSource.bindings
        .map { bindings -> bindings.filter { it.slot in 1..slotCount } }
        .distinctUntilChanged()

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

    fun setTileActionHandler(actionHandler: QSTileActionHandler) {
        qsTileActionHandler = actionHandler
    }

    fun isAccessibilityServiceStarted(): Boolean =
        qsTileActionHandler?.isRunning() ?: false

    fun startDumbScenario(scenario: DumbScenario) {
        qsTileActionHandler?.startDumbScenario(scenario)
    }

    fun startSmartScenario(resultCode: Int, data: Intent, scenario: Scenario) {
        qsTileActionHandler?.startSmartScenario(resultCode, data, scenario)
    }

    fun stopScenarios() {
        qsTileActionHandler?.stop()
    }
}

private const val TAG = "QSTileRepository"
