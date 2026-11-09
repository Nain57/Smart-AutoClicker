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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase

import android.content.Context

import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.DumbActionDetails
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.toDumbActionDetails

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import javax.inject.Inject

/** Display details of the actions of the edited dumb scenario, in their execution order. */
internal class GetEditedDumbActionsDetailsUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dumbEditionRepository: DumbEditionRepository,
) {

    /**
     * @param withPositions true to display the position of the clicks in their details.
     * @return the details of the edited actions, or null while no scenario is edited.
     */
    operator fun invoke(withPositions: Boolean): Flow<List<DumbActionDetails>?> =
        dumbEditionRepository.editedDumbScenario.map { scenario ->
            scenario?.dumbActions?.map { action -> action.toDumbActionDetails(context, withPositions) }
        }
}
