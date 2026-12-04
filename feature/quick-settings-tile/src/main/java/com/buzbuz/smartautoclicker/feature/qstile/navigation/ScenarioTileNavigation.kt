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
package com.buzbuz.smartautoclicker.feature.qstile.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.dialog

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SheetDialogContainer
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SheetDialogProperties
import com.buzbuz.smartautoclicker.feature.qstile.ui.binding.ScenarioTileScreen
import com.buzbuz.smartautoclicker.feature.qstile.ui.binding.ScenarioTileViewModel

import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/**
 * Navigation route of the [ScenarioTileScreen].
 *
 * @param scenarioName the name of the scenario to bind to a tile.
 */
@Serializable
internal data class ScenarioTileRoute(val scenarioId: Long, val isSmart: Boolean, val scenarioName: String)

/** Open the sheet binding a scenario to a Quick Settings tile slot, added to the graph by [scenarioTileSheet]. */
fun NavController.navigateToScenarioTile(scenarioId: Long, isSmart: Boolean, scenarioName: String) {
    navigate(ScenarioTileRoute(scenarioId = scenarioId, isSmart = isSmart, scenarioName = scenarioName))
}

/** Add the sheet binding a scenario to a Quick Settings tile slot to the graph of [navController]. */
fun NavGraphBuilder.scenarioTileSheet(navController: NavController) {
    dialog<ScenarioTileRoute>(dialogProperties = SheetDialogProperties) {
        val viewModel: ScenarioTileViewModel = hiltViewModel()
        val isLoaded by remember { viewModel.uiState.map { it != null } }.collectAsStateWithLifecycle(false)

        // The sheet slides in from its height when composed: it must wait for its content to be loaded
        if (!isLoaded) return@dialog
        SheetDialogContainer {
            ScenarioTileScreen(
                onDismiss = { navController.popBackStack<ScenarioTileRoute>(inclusive = true) },
                viewModel = viewModel,
            )
        }
    }
}
