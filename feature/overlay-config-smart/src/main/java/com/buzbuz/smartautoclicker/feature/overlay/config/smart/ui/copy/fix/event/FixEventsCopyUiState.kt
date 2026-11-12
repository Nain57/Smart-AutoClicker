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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.event

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.UiEvent

data class FixEventsCopyUiState(
    val items: List<FixEventCopyItem>,
    val canBeCopied: Boolean,
)

/**
 * An event being copied.
 * @param isValidForCopy false when the event is incomplete, or references items that can't be reached after the copy.
 */
data class FixEventCopyItem(
    val uiEvent: UiEvent,
    val isValidForCopy: Boolean,
)
