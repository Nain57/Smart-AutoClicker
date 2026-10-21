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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.selection

import android.content.Context

import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository

import javax.inject.Inject

/** Creates a new action of the edited event, with the default values from configuration. */
class CreateNewActionUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
) {

    /**
     * @param context the Android Context, for the default action name.
     * @param type the type of action to create.
     */
    operator fun invoke(context: Context, type: ActionType): Action {
        val builder = editionRepository.editedItemsBuilder

        return when (type) {
            ActionType.CLICK -> builder.createNewClick(context)
            ActionType.GESTURE -> builder.createNewGesture(context)
            ActionType.PAUSE -> builder.createNewPause(context)
            ActionType.SET_TEXT -> builder.createNewSetText(context)
            ActionType.SYSTEM -> builder.createNewSystemAction(context)
            ActionType.CHANGE_COUNTER -> builder.createNewChangeCounter(context)
            ActionType.TOGGLE_EVENT -> builder.createNewToggleEvent(context)
            ActionType.NOTIFICATION -> builder.createNewNotification(context)
            ActionType.INTENT -> builder.createNewIntent(context)
        }
    }
}
