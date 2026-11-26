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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import com.buzbuz.smartautoclicker.core.base.interfaces.Identifiable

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
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.tile.ScenarioTileRoute
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.tile.ScenarioTileScreen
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
 */
@Composable
fun ScenarioNavHost(
    onStartScenario: (scenario: Identifiable) -> Unit,
    onTutorialsClicked: () -> Unit,
) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = ScenarioListRoute) {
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
            SheetContainer {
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
        dialog<ScenarioTileRoute>(dialogProperties = AlertDialogProperties) {
            ScenarioTileScreen(
                onDismiss = { navController.popBackStack<ScenarioTileRoute>(inclusive = true) },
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

/**
 * Container of the dialog destinations displayed as a bottom sheet, with the same values as the overlay sheets.
 * As the View based dialogs, touching outside of the sheet doesn't dismiss it.
 */
@Composable
private fun SheetContainer(content: @Composable () -> Unit) {
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = slideInVertically(tween(SHEET_SHOW_DURATION_MS, easing = LinearOutSlowInEasing)) { it },
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = SheetMaxWidth)
                    .fillMaxWidth(),
                shape = SheetShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                // The sheet background goes behind the navigation bar, not its content
                Box(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))) {
                    content()
                }
            }
        }
    }
}

/** Full screen window, the [SheetContainer] handles the position and the insets. */
private val SheetDialogProperties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)

/** As the View based dialogs, touching outside of the alert doesn't dismiss it. */
private val AlertDialogProperties = DialogProperties(dismissOnClickOutside = false)

/** Alert that can only be closed with its own buttons. */
private val BlockingAlertDialogProperties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)

/** Same shape as Widget.Material3.BottomSheet.Modal, wider to use more of the screen in landscape. */
private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val SheetMaxWidth = 800.dp
private const val SHEET_SHOW_DURATION_MS = 250
