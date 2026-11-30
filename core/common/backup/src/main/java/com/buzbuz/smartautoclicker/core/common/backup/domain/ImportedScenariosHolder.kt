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
package com.buzbuz.smartautoclicker.core.common.backup.domain

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import javax.inject.Inject
import javax.inject.Singleton

/** Keeps the scenarios inserted by the last import, so the scenario list can highlight them. */
@Singleton
class ImportedScenariosHolder @Inject constructor() {

    private val _importedScenarios: MutableStateFlow<Set<ScenarioKey>> = MutableStateFlow(emptySet())
    /** The type and database identifier on this device of the scenarios inserted by the last import. */
    val importedScenarios: StateFlow<Set<ScenarioKey>> = _importedScenarios.asStateFlow()

    internal fun setImported(scenarios: Set<ScenarioKey>) {
        _importedScenarios.value = scenarios
    }

    fun clear() {
        _importedScenarios.value = emptySet()
    }
}
