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
package com.buzbuz.smartautoclicker.feature.launcher.domain.usecase

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

import javax.inject.Inject

/** Changes the name of an existing scenario. */
class RenameScenarioUseCase @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val smartRepository: SmartRepository,
    private val dumbRepository: IDumbRepository,
) {

    /**
     * @param scenarioId the database identifier of the scenario to rename.
     * @param isSmart true if the scenario to rename is a smart scenario, false for a dumb one.
     * @param newName the new name of the scenario.
     */
    suspend operator fun invoke(scenarioId: Long, isSmart: Boolean, newName: String) {
        withContext(ioDispatcher) {
            if (isSmart) smartRepository.renameScenario(scenarioId, newName)
            else dumbRepository.renameDumbScenario(scenarioId, newName)
        }
    }
}
