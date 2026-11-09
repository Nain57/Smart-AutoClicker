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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.brief

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionBriefVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem

/** State of the [SmartActionsBriefMenu]. */
data class SmartActionsBriefUiState(
    val actions: List<ActionUiItem>,
    /** The index of the action displayed in the brief. 0 when there is no actions. */
    val focusedIndex: Int,
    /**
     * What the screen displays: the focused action, or the gesture being recorded and then the recorded one, until its
     * action is focused. Null when there is nothing to display.
     */
    val visualization: ActionBriefVisualization?,
    val mode: SmartActionsBriefMode,
    /** False while a tutorial is running: the brief panel must stay displayed for its instructions. */
    val isAutoHideEnabled: Boolean,
    /** True when there are actions to copy, proposed with the creation of a new action. */
    val isCopyAvailable: Boolean,
)

enum class SmartActionsBriefMode {
    IDLE,
    GESTURE_CAPTURE,
    /** An action is executed: the screen must be left to it. */
    ACTION_TESTING,
}
