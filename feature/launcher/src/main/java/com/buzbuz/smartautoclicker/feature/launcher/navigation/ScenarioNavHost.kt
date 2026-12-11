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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute

import com.buzbuz.smartautoclicker.core.base.interfaces.Identifiable
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SheetDialogContainer
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SheetDialogProperties
import com.buzbuz.smartautoclicker.core.common.navigation.BackupRoute
import com.buzbuz.smartautoclicker.core.common.navigation.ScenarioTileRoute
import com.buzbuz.smartautoclicker.core.common.navigation.ScreenEntries
import com.buzbuz.smartautoclicker.core.common.navigation.TutorialRoute

import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.copy.ScenarioCopyRoute
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.copy.ScenarioCopyScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.creation.ScenarioCreationScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.ScenarioListScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.migration.ConditionsMigrationScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.rename.ScenarioRenameRoute
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.rename.ScenarioRenameScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.settings.SettingsScreen
import com.buzbuz.smartautoclicker.feature.launcher.ui.settings.permissions.PermissionsScreen

import kotlinx.serialization.Serializable

@Serializable
internal data object ScenarioListRoute

@Serializable
internal data object ScenarioCreationRoute

@Serializable
internal data object ConditionsMigrationRoute

/** @param scrollToPro true to show the Pro purchase field, at the bottom of the settings. */
@Serializable
internal data class SettingsRoute(val scrollToPro: Boolean = false)

@Serializable
internal data object PermissionsRoute

/**
 * Screens of the [com.buzbuz.smartautoclicker.scenarios.ScenarioActivity].
 *
 * @param screenEntries the screens contributed to this graph by other feature modules.
 */
@Composable
fun ScenarioNavHost(
    onStartScenario: (scenario: Identifiable) -> Unit,
    screenEntries: Set<ScreenEntries>,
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
                    navController.navigate(
                        ScenarioTileRoute(
                            scenarioId = item.scenario.id.databaseId,
                            isSmart = item is ScenarioListUiState.Item.ScenarioItem.Smart,
                            scenarioName = item.displayName,
                        )
                    )
                },
                onBackupClicked = { navController.navigate(BackupRoute) },
                onConditionMigrationRequired = {
                    // The list requests it again when the Activity is recreated, the dialog is already shown
                    navController.navigate(ConditionsMigrationRoute) { launchSingleTop = true }
                },
                onTutorialsClicked = { navController.navigate(TutorialRoute) },
                onSettingsClicked = { navController.navigate(SettingsRoute()) },
                onProSettingsClicked = { navController.navigate(SettingsRoute(scrollToPro = true)) },
            )
        }
        composable<SettingsRoute> { backStackEntry ->
            SettingsScreen(
                onNavigateUp = { navController.popBackStack<SettingsRoute>(inclusive = true) },
                onPermissionsClick = { navController.navigate(PermissionsRoute) },
                scrollToPro = backStackEntry.toRoute<SettingsRoute>().scrollToPro,
            )
        }
        composable<PermissionsRoute> {
            PermissionsScreen(onNavigateUp = { navController.popBackStack<PermissionsRoute>(inclusive = true) })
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
        screenEntries.forEach { entries -> with(entries) { register(navController) } }
    }
}

/** As the View based dialogs, touching outside of the alert doesn't dismiss it. */
private val AlertDialogProperties = DialogProperties(dismissOnClickOutside = false)

/** Alert that can only be closed with its own buttons. */
private val BlockingAlertDialogProperties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
