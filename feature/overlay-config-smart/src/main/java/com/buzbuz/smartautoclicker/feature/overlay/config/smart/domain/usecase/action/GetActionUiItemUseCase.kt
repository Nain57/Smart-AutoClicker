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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import android.content.Context

import com.buzbuz.smartautoclicker.core.common.intents.application.AndroidApplicationsRepository
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getActionDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getIconRes

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class GetActionUiItemUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val applicationsRepository: AndroidApplicationsRepository,
) {

    /**
     * @param parent the event of the action, to describe the conditions it refers to.
     * @param isInError true if the action must be displayed in error. Defaults to its completeness.
     */
    operator fun invoke(action: Action, parent: Event?, isInError: Boolean = !action.isComplete()): ActionUiItem =
        ActionUiItem(
            id = action.id,
            icon = action.getIconRes(),
            name = action.name.orEmpty(),
            description = action.getActionDescription(context, applicationsRepository, parent, isInError),
            isInError = isInError,
        )
}
