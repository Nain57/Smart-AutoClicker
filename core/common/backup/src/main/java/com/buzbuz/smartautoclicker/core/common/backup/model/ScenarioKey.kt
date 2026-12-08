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
package com.buzbuz.smartautoclicker.core.common.backup.model

/**
 * Identifies a scenario by its type and database identifier.
 * In a backup, the identifier is the one of the scenario on the device that has created the backup: a smart and a
 * simple scenario can share the same identifier.
 *
 * @param type the type of the scenario.
 * @param id the database identifier of the scenario.
 */
data class ScenarioKey(val type: Type, val id: Long) {

    /** The types of scenario. */
    enum class Type {
        /** A scenario based on image and text detection. */
        SMART,
        /** A scenario repeating a list of actions, without detection. */
        DUMB,
    }

    override fun toString(): String = "${type.name.lowercase()}/$id"
}
