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
package com.buzbuz.smartautoclicker.core.common.backup.domain.model

/**
 * Identifies a scenario by its type and database identifier.
 * In a backup, the identifier is the one of the scenario on the device that has created the backup: a smart and a
 * simple scenario can share the same identifier.
 */
data class ScenarioKey(val type: Type, val id: Long) {

    enum class Type { SMART, DUMB }

    override fun toString(): String = "${type.name.lowercase()}/$id"
}
