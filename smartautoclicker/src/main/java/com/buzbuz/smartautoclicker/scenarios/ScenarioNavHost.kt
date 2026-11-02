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
package com.buzbuz.smartautoclicker.scenarios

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

import com.buzbuz.smartautoclicker.scenarios.creation.ScenarioCreationScreen
import com.buzbuz.smartautoclicker.scenarios.list.ScenarioListScreen
import com.buzbuz.smartautoclicker.scenarios.list.model.BackupRequest
import com.buzbuz.smartautoclicker.scenarios.list.model.ScenarioListUiState

import kotlinx.serialization.Serializable

@Serializable
internal data object ScenarioListRoute

@Serializable
internal data object ScenarioCreationRoute

/**
 * Screens of the [ScenarioActivity].
 * The navigation to the screens that are not migrated to Compose yet, or that are outside of this graph, is
 * delegated to the caller.
 */
@Composable
internal fun ScenarioNavHost(
    onStartScenario: (ScenarioListUiState.Item.ScenarioItem) -> Unit,
    onCopyScenario: (ScenarioListUiState.Item.ScenarioItem.Valid) -> Unit,
    onBackupRequested: (BackupRequest) -> Unit,
    onConditionMigrationRequired: () -> Unit,
    onTutorialsClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = ScenarioListRoute) {
        composable<ScenarioListRoute> {
            ScenarioListScreen(
                onStartScenario = onStartScenario,
                onCreateScenario = { navController.navigate(ScenarioCreationRoute) },
                onCopyScenario = onCopyScenario,
                onBackupRequested = onBackupRequested,
                onConditionMigrationRequired = onConditionMigrationRequired,
                onTutorialsClicked = onTutorialsClicked,
                onSettingsClicked = onSettingsClicked,
            )
        }
        dialog<ScenarioCreationRoute>(dialogProperties = SheetDialogProperties) {
            SheetContainer {
                ScenarioCreationScreen(
                    onDismiss = { navController.popBackStack<ScenarioCreationRoute>(inclusive = true) },
                )
            }
        }
    }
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

/** Same shape as Widget.Material3.BottomSheet.Modal, wider to use more of the screen in landscape. */
private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val SheetMaxWidth = 800.dp
private const val SHEET_SHOW_DURATION_MS = 250
