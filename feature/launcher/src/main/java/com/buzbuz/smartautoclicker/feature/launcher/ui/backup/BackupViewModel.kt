/*
 * Copyright (C) 2023 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.launcher.ui.backup

import android.net.Uri

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute

import com.buzbuz.smartautoclicker.core.common.backup.domain.Backup
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.BackupScenariosUseCase

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import javax.inject.Inject

/** Handles the state of a backup, import or export. */
@HiltViewModel
class BackupViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val backupScenarios: BackupScenariosUseCase,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<BackupRoute>()

    private val _uiState = MutableStateFlow(BackupUiState(route.isImport, BackupStep.FileSelection))
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    /** @param uri the backup file selected by the user, provided by the DocumentProvider. */
    fun startBackup(uri: Uri) {
        if (_uiState.value.step != BackupStep.FileSelection) return

        _uiState.update { it.copy(step = BackupStep.Loading(progress = 0, maxProgress = 0)) }
        viewModelScope.launch {
            val backupFlow =
                if (route.isImport) backupScenarios.import(uri)
                else backupScenarios.export(uri, route.dumbScenarioIds, route.smartScenarioIds)

            backupFlow.collect { backup ->
                _uiState.update { it.copy(step = backup.toBackupStep()) }
            }
        }
    }

    private fun Backup.toBackupStep(): BackupStep =
        when (this) {
            is Backup.Loading -> BackupStep.Loading(progress = progress ?: 0, maxProgress = maxProgress ?: 0)
            Backup.Verification -> BackupStep.Verification
            Backup.Error -> BackupStep.Error
            is Backup.Completed -> BackupStep.Completed(successCount, failureCount, compatWarning)
        }
}
