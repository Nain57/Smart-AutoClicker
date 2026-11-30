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

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.feature.qstile.navigation.ScenarioTileRoute

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
internal class ScenarioTileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val qsTileRepository: QSTileRepository,
    private val appComponentsProvider: AppComponentsProvider,
    smartRepository: SmartRepository,
    dumbRepository: IDumbRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ScenarioTileRoute>()

    /** The configuration edited by the user. Null until the current binding of the scenario is loaded. */
    private val config = MutableStateFlow<TileConfig?>(null)
    private val bindState = MutableStateFlow<BindState>(BindState.Configuring)

    private val slots: Flow<List<TileSlotItem>> = combine(
        qsTileRepository.tileBindings,
        smartRepository.scenarios,
        dumbRepository.dumbScenarios,
    ) { bindings, smartScenarios, dumbScenarios ->
        (1..qsTileRepository.slotCount).map { slot ->
            val binding = bindings.find { it.slot == slot }
            TileSlotItem(
                slot = slot,
                boundScenarioName = when {
                    binding == null -> null
                    binding.isSmart -> smartScenarios.find { it.id.databaseId == binding.scenarioId }?.name
                    else -> dumbScenarios.find { it.id.databaseId == binding.scenarioId }?.name
                },
            )
        }
    }

    /** The state of the ui. Null while loading. */
    val uiState: StateFlow<ScenarioTileUiState?> =
        combine(slots, config, bindState) { slots, config, state ->
            config ?: return@combine null

            val selectedSlot = config.selectedSlot ?: slots.firstOrNull { it.boundScenarioName == null }?.slot
            ScenarioTileUiState(
                scenarioName = route.scenarioName,
                slots = slots,
                selectedSlot = selectedSlot,
                autoStart = config.autoStart,
                hideOverlay = config.autoStart && config.hideOverlay,
                hideOverlayEnabled = config.autoStart,
                canBeConfirmed = selectedSlot != null && state == BindState.Configuring,
                deleteVisible = config.wasBound,
                canBeDeleted = config.wasBound && state == BindState.Configuring,
                boundTile = (state as? BindState.Bound)?.tile,
                isUnbound = state == BindState.Unbound,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    init {
        viewModelScope.launch {
            val binding = qsTileRepository.tileBindings.first().find { it.isBindingOfRoute() }
            config.value = TileConfig(
                selectedSlot = binding?.slot,
                autoStart = binding?.autoStart ?: false,
                hideOverlay = binding?.hideOverlay ?: false,
                wasBound = binding != null,
            )
        }
    }

    fun selectSlot(slot: Int) {
        if (slot !in 1..qsTileRepository.slotCount) return
        config.update { it?.copy(selectedSlot = slot) }
    }

    fun setAutoStart(enabled: Boolean) {
        config.update { current -> current?.copy(autoStart = enabled, hideOverlay = enabled && current.hideOverlay) }
    }

    fun setHideOverlay(enabled: Boolean) {
        config.update { if (it == null || !it.autoStart) it else it.copy(hideOverlay = enabled) }
    }

    /** Bind the scenario to the selected slot, replacing the scenario previously bound to it. */
    fun confirm() {
        val state = uiState.value ?: return
        val slot = state.selectedSlot ?: return
        if (!state.canBeConfirmed) return

        bindState.value = BindState.Binding
        viewModelScope.launch {
            qsTileRepository.bindTile(
                TileBinding(
                    slot = slot,
                    scenarioId = route.scenarioId,
                    isSmart = route.isSmart,
                    autoStart = state.autoStart,
                    hideOverlay = state.hideOverlay,
                )
            )

            bindState.value = BindState.Bound(
                BoundTile(
                    slot = slot,
                    componentName = appComponentsProvider.tileServiceComponentNames.getOrNull(slot - 1),
                )
            )
        }
    }

    /** Remove the tile binding of the scenario, then close the dialog. */
    fun delete() {
        if (uiState.value?.canBeDeleted != true) return

        bindState.value = BindState.Unbinding
        viewModelScope.launch {
            qsTileRepository.unbindScenarioTile(route.scenarioId, route.isSmart)
            bindState.value = BindState.Unbound
        }
    }

    private fun TileBinding.isBindingOfRoute(): Boolean =
        scenarioId == route.scenarioId && isSmart == route.isSmart

    /**
     * @param selectedSlot the slot selected by the user, or the one of the existing binding. Null to use the first
     * free one.
     * @param wasBound true if the scenario was bound to a tile when the dialog was opened.
     */
    private data class TileConfig(
        val selectedSlot: Int?,
        val autoStart: Boolean,
        val hideOverlay: Boolean,
        val wasBound: Boolean,
    )

    private sealed interface BindState {
        data object Configuring : BindState
        data object Binding : BindState
        data class Bound(val tile: BoundTile) : BindState
        data object Unbinding : BindState
        data object Unbound : BindState
    }
}
