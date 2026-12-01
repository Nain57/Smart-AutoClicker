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
package com.buzbuz.smartautoclicker.core.base

/**
 * Identifies a scenario on this device by its type and database identifier: a smart and a dumb scenario can share the
 * same identifier.
 */
sealed interface ScenarioRef {

    /** The database identifier of the scenario. */
    val id: Long

    data class Smart(override val id: Long) : ScenarioRef

    data class Dumb(override val id: Long) : ScenarioRef
}
