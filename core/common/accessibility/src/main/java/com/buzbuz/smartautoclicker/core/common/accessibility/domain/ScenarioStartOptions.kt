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
package com.buzbuz.smartautoclicker.core.common.accessibility.domain

/**
 * Options applied once the scenario is loaded.
 *
 * @param autoStart true to start playing the scenario as soon as it is loaded.
 * @param hideOverlay true to hide the overlay once the scenario is playing. Ignored without [autoStart].
 */
data class ScenarioStartOptions(
    val autoStart: Boolean = false,
    val hideOverlay: Boolean = false,
)
