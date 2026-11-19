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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem

/**
 * State of the [ScreenConditionSelectionDialog].
 *
 * @param conditions the selectable conditions, in the order given by the caller.
 * @param isFirstDetectedSelectable true to offer the "first detected condition" choice before the conditions.
 */
data class ScreenConditionSelectionUiState(
    val conditions: List<ScreenConditionUiItem>,
    val isFirstDetectedSelectable: Boolean = false,
)
