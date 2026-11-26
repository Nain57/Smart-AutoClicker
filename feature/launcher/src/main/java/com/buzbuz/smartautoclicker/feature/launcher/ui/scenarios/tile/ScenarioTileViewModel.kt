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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.tile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
class ScenarioTileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val qsTileRepository: QSTileRepository,
    private val appComponentsProvider: AppComponentsProvider,
    smartRepository: SmartRepository,
    dumbRepository: IDumbRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ScenarioTileRoute>()

    /** The slot selected by the user, null until the user selects one. */
    private val userSelectedSlot = MutableStateFlow<Int?>(null)
    private val autoStart = MutableStateFlow(false)
    private val hideOverlay = MutableStateFlow(false)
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
        combine(slots, userSelectedSlot, autoStart, hideOverlay, bindState) { slots, userSlot, auto, hide, state ->
            val selectedSlot = userSlot ?: slots.firstOrNull { it.boundScenarioName == null }?.slot
            ScenarioTileUiState(
                scenarioName = route.scenarioName,
                slots = slots,
                selectedSlot = selectedSlot,
                autoStart = auto,
                hideOverlay = auto && hide,
                hideOverlayEnabled = auto,
                canBeConfirmed = selectedSlot != null && state == BindState.Configuring,
                boundTile = (state as? BindState.Bound)?.tile,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun selectSlot(slot: Int) {
        if (slot !in 1..qsTileRepository.slotCount) return
        userSelectedSlot.value = slot
    }

    fun setAutoStart(enabled: Boolean) {
        autoStart.value = enabled
        if (!enabled) hideOverlay.value = false
    }

    fun setHideOverlay(enabled: Boolean) {
        if (!autoStart.value) return
        hideOverlay.value = enabled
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

    private sealed interface BindState {
        data object Configuring : BindState
        data object Binding : BindState
        data class Bound(val tile: BoundTile) : BindState
    }
}
