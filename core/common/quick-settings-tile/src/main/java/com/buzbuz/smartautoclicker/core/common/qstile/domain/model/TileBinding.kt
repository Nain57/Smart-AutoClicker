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
package com.buzbuz.smartautoclicker.core.common.qstile.domain.model

/**
 * The binding of a scenario to a Quick Settings tile.
 *
 * @param slot the tile slot, from 1 to [com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository.slotCount].
 * @param scenarioId the database identifier of the scenario, in the database selected by [isSmart].
 * @param isSmart true for a smart scenario, false for a dumb one.
 * @param autoStart true to start playing the scenario as soon as it is loaded by the tile.
 * @param hideOverlay true to hide the overlay once the scenario is auto-started. Always false when [autoStart] is false.
 */
data class TileBinding(
    val slot: Int,
    val scenarioId: Long,
    val isSmart: Boolean,
    val autoStart: Boolean,
    val hideOverlay: Boolean,
)
