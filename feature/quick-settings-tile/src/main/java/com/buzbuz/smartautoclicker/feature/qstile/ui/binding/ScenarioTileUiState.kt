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

import android.content.ComponentName

/**
 * State of the [ScenarioTileScreen].
 *
 * @param scenarioName the name of the scenario to bind.
 * @param slots every tile slot, ordered by slot.
 * @param selectedSlot the slot to bind the scenario to, null if none is selected.
 * @param hideOverlayEnabled false while auto-start is off: the overlay can only be hidden once the scenario plays.
 * @param deleteVisible true if the scenario was bound to a tile when the dialog was opened, the binding can be deleted.
 * @param canBeDeleted false while the binding is being saved or deleted.
 * @param boundTile non null once the scenario is bound, the dialog should then be closed.
 * @param isUnbound true once the tile binding of the scenario is deleted, the dialog should then be closed.
 */
internal data class ScenarioTileUiState(
    val scenarioName: String,
    val slots: List<TileSlotItem>,
    val selectedSlot: Int?,
    val autoStart: Boolean,
    val hideOverlay: Boolean,
    val hideOverlayEnabled: Boolean,
    val canBeConfirmed: Boolean,
    val deleteVisible: Boolean,
    val canBeDeleted: Boolean,
    val boundTile: BoundTile?,
    val isUnbound: Boolean,
)

/** @param boundScenarioName the name of the scenario bound to this slot, null if it is free. */
internal data class TileSlotItem(
    val slot: Int,
    val boundScenarioName: String?,
)

/** @param componentName the tile service of the slot, to request its addition to the Quick Settings. */
internal data class BoundTile(
    val slot: Int,
    val componentName: ComponentName?,
)
