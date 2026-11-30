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
package com.buzbuz.smartautoclicker.feature.backup.navigation

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

import com.buzbuz.smartautoclicker.feature.backup.ui.export.ExportScreen
import com.buzbuz.smartautoclicker.feature.backup.ui.home.BackupHomeScreen
import com.buzbuz.smartautoclicker.feature.backup.ui.importing.ImportScreen
import com.buzbuz.smartautoclicker.feature.backup.ui.importing.rememberBackupFilePicker

import kotlinx.serialization.Serializable

/** Route of the backup home screen, the entry point of the backup graph added by [backupGraph]. */
@Serializable
data object BackupHomeRoute

@Serializable
internal data object ExportRoute

/** @param fileUri the backup file chosen by the user, provided by the DocumentProvider. */
@Serializable
internal data class ImportRoute(val fileUri: String)

/** Open the backup home screen, added to the graph by [backupGraph]. */
fun NavController.navigateToBackup() {
    navigate(BackupHomeRoute)
}

/** Add the backup screens (home, export, import) to the graph of [navController]. */
fun NavGraphBuilder.backupGraph(navController: NavController) {
    composable<BackupHomeRoute> {
        val pickBackupFile = rememberBackupFilePicker { fileUri ->
            navController.navigate(ImportRoute(fileUri.toString()))
        }

        BackupHomeScreen(
            onNavigateUp = dropUnlessResumed { navController.popBackStack<BackupHomeRoute>(inclusive = true) },
            onExportClick = dropUnlessResumed { navController.navigate(ExportRoute) },
            onImportClick = dropUnlessResumed(block = pickBackupFile),
        )
    }
    composable<ExportRoute> {
        ExportScreen(
            onClose = { navController.popBackStack<ExportRoute>(inclusive = true) },
        )
    }
    composable<ImportRoute> {
        ImportScreen(
            onNavigateUp = { navController.popBackStack<ImportRoute>(inclusive = true) },
            onImportFinished = { navController.popBackStack<BackupHomeRoute>(inclusive = true) },
        )
    }
}
