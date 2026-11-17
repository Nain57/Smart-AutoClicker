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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy

import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetActionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.GetActionMissingReferencesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action.FixActionCopyItem
import javax.inject.Inject

/** Get the item displaying an action being copied, with the references it is missing once copied. */
class GetFixActionCopyItemUseCase @Inject constructor(
    private val getActionMissingReferencesUseCase: GetActionMissingReferencesUseCase,
    private val getActionUiItem: GetActionUiItemUseCase,
) {

    /**
     * @param eventsToCopy the events copied alongside the action, its references to them are valid.
     * @param parent the event of the action, to describe the conditions it refers to.
     * @param eventGroupsToCopy the event groups copied alongside the action, its references to them are valid.
     */
    suspend operator fun invoke(
        action: Action,
        eventsToCopy: List<Event>,
        parent: Event? = null,
        eventGroupsToCopy: List<EventGroup> = emptyList(),
    ): FixActionCopyItem {
        val missingReferences =
            getActionMissingReferencesUseCase(action, eventsToCopy, eventGroupsToCopy).missingReferences
        return FixActionCopyItem(
            uiAction = getActionUiItem(action = action, parent = parent, isInError = missingReferences.isNotEmpty()),
            missingReferences = missingReferences,
        )
    }
}