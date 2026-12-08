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
package com.buzbuz.smartautoclicker.core.common.backup.internal

import com.buzbuz.smartautoclicker.core.common.backup.ImportedScenariosHolder
import com.buzbuz.smartautoclicker.core.common.backup.model.ScenarioKey

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ImportedScenariosHolderImpl @Inject constructor() : ImportedScenariosHolder {

    private val _importedScenarios: MutableStateFlow<Set<ScenarioKey>> = MutableStateFlow(emptySet())
    override val importedScenarios: StateFlow<Set<ScenarioKey>> = _importedScenarios.asStateFlow()

    fun setImported(scenarios: Set<ScenarioKey>) {
        _importedScenarios.value = scenarios
    }

    override fun clear() {
        _importedScenarios.value = emptySet()
    }
}
