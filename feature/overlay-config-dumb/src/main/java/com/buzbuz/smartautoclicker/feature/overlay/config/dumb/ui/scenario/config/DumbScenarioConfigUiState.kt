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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.scenario.config

import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.InfiniteValueUiState

/**
 * State of the [DumbScenarioConfigPage].
 *
 * @param name the name of the dumb scenario.
 * @param isNameInError true if the name is not valid.
 * @param repeat the number of times the dumb scenario is repeated.
 * @param maxDuration the maximum duration of the dumb scenario execution, in minutes.
 * @param randomizeChecked true if the anti-detection is enabled.
 */
internal data class DumbScenarioConfigUiState(
    val name: String,
    val isNameInError: Boolean,
    val repeat: InfiniteValueUiState,
    val maxDuration: InfiniteValueUiState,
    val randomizeChecked: Boolean,
)
