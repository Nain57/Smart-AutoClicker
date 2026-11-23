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

/** Copies an existing scenario, with all its content, into a new scenario. */
class CopyScenarioUseCase @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val smartRepository: SmartRepository,
    private val dumbRepository: IDumbRepository,
) {

    /**
     * @param scenarioId the database identifier of the scenario to copy.
     * @param isSmart true if the scenario to copy is a smart scenario, false for a dumb one.
     * @param copyName the name of the new scenario.
     *
     * @return true if the copy is successful, false if not.
     */
    suspend operator fun invoke(scenarioId: Long, isSmart: Boolean, copyName: String): Boolean =
        withContext(ioDispatcher) {
            if (isSmart) smartRepository.addScenarioCopy(scenarioId, copyName)
            else dumbRepository.addDumbScenarioCopy(scenarioId, copyName)
        }
}
