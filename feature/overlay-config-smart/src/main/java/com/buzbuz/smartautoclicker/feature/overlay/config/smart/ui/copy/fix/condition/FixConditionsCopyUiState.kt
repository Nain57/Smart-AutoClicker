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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition

import androidx.annotation.DrawableRes

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference

data class FixConditionsCopyUiState(
    val items: List<FixConditionCopyItem>,
    val canBeCopied: Boolean,
)

/**
 * A condition being copied.
 * @param icon the icon of the condition type.
 * @param missingReferences the items referenced by the condition that can't be found in the edited event.
 */
data class FixConditionCopyItem(
    val id: Identifier,
    @param:DrawableRes val icon: Int,
    val name: String,
    val missingReferences: List<MissingCopyReference>,
) {
    val isValidForCopy: Boolean
        get() = missingReferences.isEmpty()
}
