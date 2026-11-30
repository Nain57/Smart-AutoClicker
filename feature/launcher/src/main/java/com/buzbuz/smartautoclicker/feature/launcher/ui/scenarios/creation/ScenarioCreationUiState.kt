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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.creation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.feature.launcher.R

/** State of the [ScenarioCreationDialog]. */
data class ScenarioCreationUiState(
    val name: String,
    val nameError: Boolean,
    val selectedType: ScenarioType,
    /** True to warn the user that the smart scenarios are limited without the pro mode. */
    val showPaidLimitationWarning: Boolean,
    val canBeSaved: Boolean,
    /** True once the scenario is saved in the database, the dialog should then be closed. */
    val isCreated: Boolean,
)

enum class ScenarioType(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:DrawableRes val icon: Int,
) {
    DUMB(R.string.ds_scenario_type_dumb, R.string.item_desc_dumb_scenario, R.drawable.ds_ic_scenario_dumb),
    SMART(R.string.ds_scenario_type_smart, R.string.item_desc_smart_scenario, R.drawable.ds_ic_scenario_smart),
}
