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

/** The state of a Quick Settings tile slot, independent of the Android Tile API. */
sealed interface TileSlotState {

    /** No scenario is bound to this slot. */
    data object Unbound : TileSlotState

    /** The bound scenario can be started. */
    data class Ready(val scenarioName: String) : TileSlotState

    /** The bound scenario is loaded: a tap stops it. */
    data class Running(val scenarioName: String) : TileSlotState

    /** The bound scenario can't be started right now. */
    data class Unavailable(val scenarioName: String, val reason: UnavailableReason) : TileSlotState

    enum class UnavailableReason {
        OTHER_SCENARIO_RUNNING,
        TUTORIAL_RUNNING,
    }
}
