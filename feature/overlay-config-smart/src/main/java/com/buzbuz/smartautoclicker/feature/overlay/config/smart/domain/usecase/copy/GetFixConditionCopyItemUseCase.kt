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

import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getConditionIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.GetConditionMissingReferencesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition.FixConditionCopyItem
import javax.inject.Inject

/** Get the item displaying a condition being copied, with the references it is missing once copied. */
class GetFixConditionCopyItemUseCase @Inject constructor(
    private val getConditionMissingReferencesUseCase: GetConditionMissingReferencesUseCase,
) {

    /** @param eventsToCopy the events copied alongside the condition. */
    operator fun invoke(condition: Condition, eventsToCopy: List<Event> = emptyList()): FixConditionCopyItem =
        FixConditionCopyItem(
            id = condition.id,
            icon = condition.getConditionIconRes(),
            name = condition.name,
            missingReferences = getConditionMissingReferencesUseCase(condition, eventsToCopy).missingReferences,
        )
}