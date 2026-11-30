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
package com.buzbuz.smartautoclicker.feature.launcher.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import com.buzbuz.smartautoclicker.core.base.interfaces.Identifiable
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SheetDialogContainer
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SheetDialogProperties

import com.buzbuz.smartautoclicker.feature.launcher.ui.backup.BackupRoute
import com.buzbuz.smartautoclicker.feature.launcher.ui.backup.BackupScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.copy.ScenarioCopyRoute
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.copy.ScenarioCopyScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.creation.ScenarioCreationScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.ScenarioListScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.BackupRequest
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.migration.ConditionsMigrationScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.rename.ScenarioRenameRoute
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.rename.ScenarioRenameScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.settings.SettingsScreen

import kotlinx.serialization.Serializable

@Serializable
internal data object ScenarioListRoute

@Serializable
internal data object ScenarioCreationRoute

@Serializable
internal data object ConditionsMigrationRoute

@Serializable
internal data object SettingsRoute

/**
 * Screens of the [com.buzbuz.smartautoclicker.scenarios.ScenarioActivity].
 * The navigation to the screens that are not migrated to Compose yet, or that are outside of this graph, is
 * delegated to the caller.
 *
 * @param onScenarioTileClicked navigates to the screen binding a scenario to a Quick Settings tile, added to the graph
 * by [externalDestinations].
 * @param externalDestinations the destinations of the graph provided by other feature modules.
 */
@Composable
fun ScenarioNavHost(
    onStartScenario: (scenario: Identifiable) -> Unit,
    onTutorialsClicked: () -> Unit,
    onScenarioTileClicked: NavController.(scenarioId: Long, isSmart: Boolean, scenarioName: String) -> Unit,
    externalDestinations: NavGraphBuilder.(NavController) -> Unit,
) {
    val navController = rememberNavController()

    // Same horizontal slide as the system Activity transitions, used by the screens outside of this graph
    NavHost(
        navController = navController,
        startDestination = ScenarioListRoute,
        enterTransition = { slideIntoContainer(SlideDirection.Start) },
        exitTransition = { slideOutOfContainer(SlideDirection.Start) },
        popEnterTransition = { slideIntoContainer(SlideDirection.End) },
        popExitTransition = { slideOutOfContainer(SlideDirection.End) },
    ) {
        composable<ScenarioListRoute> {
            ScenarioListScreen(
                onStartScenario = { onStartScenario(it.scenario) },
                onCreateScenario = { navController.navigate(ScenarioCreationRoute) },
                onCopyScenario = { item ->
                    navController.navigate(
                        ScenarioCopyRoute(
                            scenarioId = item.scenario.id.databaseId,
                            isSmart = item is ScenarioListUiState.Item.ScenarioItem.Smart,
                            defaultName = item.displayName,
                        )
                    )
                },
                onRenameScenario = { item ->
                    navController.navigate(
                        ScenarioRenameRoute(
                            scenarioId = item.scenario.id.databaseId,
                            isSmart = item is ScenarioListUiState.Item.ScenarioItem.Smart,
                            currentName = item.displayName,
                        )
                    )
                },
                onTileClicked = { item ->
                    navController.onScenarioTileClicked(
                        item.scenario.id.databaseId,
                        item is ScenarioListUiState.Item.ScenarioItem.Smart,
                        item.displayName,
                    )
                },
                onBackupRequested = { request -> navController.navigate(request.toRoute()) },
                onConditionMigrationRequired = {
                    // The list requests it again when the Activity is recreated, the dialog is already shown
                    navController.navigate(ConditionsMigrationRoute) { launchSingleTop = true }
                },
                onTutorialsClicked = onTutorialsClicked,
                onSettingsClicked = { navController.navigate(SettingsRoute) },
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(onNavigateUp = { navController.popBackStack<SettingsRoute>(inclusive = true) })
        }
        dialog<ScenarioCreationRoute>(dialogProperties = SheetDialogProperties) {
            SheetDialogContainer {
                ScenarioCreationScreen(
                    onDismiss = { navController.popBackStack<ScenarioCreationRoute>(inclusive = true) },
                )
            }
        }
        dialog<ScenarioCopyRoute>(dialogProperties = AlertDialogProperties) {
            ScenarioCopyScreen(
                onDismiss = { navController.popBackStack<ScenarioCopyRoute>(inclusive = true) },
            )
        }
        dialog<ScenarioRenameRoute>(dialogProperties = AlertDialogProperties) {
            ScenarioRenameScreen(
                onDismiss = { navController.popBackStack<ScenarioRenameRoute>(inclusive = true) },
            )
        }
        dialog<ConditionsMigrationRoute>(dialogProperties = BlockingAlertDialogProperties) {
            ConditionsMigrationScreen(
                onDismiss = { navController.popBackStack<ConditionsMigrationRoute>(inclusive = true) },
            )
        }
        dialog<BackupRoute>(dialogProperties = BlockingAlertDialogProperties) {
            BackupScreen(
                onDismiss = { navController.popBackStack<BackupRoute>(inclusive = true) },
            )
        }
        externalDestinations(navController)
    }
}

private fun BackupRequest.toRoute(): BackupRoute =
    when (this) {
        BackupRequest.Import -> BackupRoute(isImport = true)
        is BackupRequest.Export -> BackupRoute(
            isImport = false,
            smartScenarioIds = smartScenarioIds.toList(),
            dumbScenarioIds = dumbScenarioIds.toList(),
        )
    }

/** As the View based dialogs, touching outside of the alert doesn't dismiss it. */
private val AlertDialogProperties = DialogProperties(dismissOnClickOutside = false)

/** Alert that can only be closed with its own buttons. */
private val BlockingAlertDialogProperties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
