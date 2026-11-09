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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem

data class FixActionsCopyUiState(
    val items: List<FixActionCopyItem>,
    val canBeCopied: Boolean,
)

/**
 * An action being copied.
 * @param uiAction the details for the action.
 * @param missingReferences the items referenced by the action that can't be found in the edited event.
 */
data class FixActionCopyItem(
    val uiAction: ActionUiItem,
    val missingReferences: List<MissingCopyReference>,
) {
    val isValidForCopy: Boolean
        get() = missingReferences.isEmpty()
}
