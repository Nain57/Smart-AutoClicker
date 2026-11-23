/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.migration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.domain.SmartRepository

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
class ConditionsMigrationViewModel @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val smartRepository: SmartRepository,
) : ViewModel() {

    private val migrationState: MutableStateFlow<MigrationState> = MutableStateFlow(MigrationState.NOT_STARTED)

    val uiState: StateFlow<ConditionsMigrationUiState> =
        combine(migrationState, smartRepository.legacyConditionsCount, ::ConditionsMigrationUiState)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ConditionsMigrationUiState(migrationState.value, conditionsCount = 0),
            )

    fun startMigration() {
        if (migrationState.value != MigrationState.NOT_STARTED) return

        migrationState.value = MigrationState.STARTED
        viewModelScope.launch(ioDispatcher) {
            val isSuccess = smartRepository.migrateLegacyImageConditions()
            migrationState.value =
                if (isSuccess) MigrationState.FINISHED
                else MigrationState.FINISHED_WITH_ERROR
        }
    }
}
