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
package com.buzbuz.smartautoclicker.core.domain.model.legacy

/**
 * An image condition whose bitmap is still stored in the legacy raw pixels format.
 *
 * @param id the database identifier of the condition.
 * @param name the name of the condition.
 * @param path the path of the legacy bitmap file.
 * @param width the width of the condition area.
 * @param height the height of the condition area.
 */
data class LegacyImageCondition(
    val id: Long,
    val name: String,
    val path: String,
    val width: Int,
    val height: Int,
)
