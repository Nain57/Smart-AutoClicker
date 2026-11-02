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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.brief

import android.graphics.PointF

import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureDescription
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.copy.DumbActionDetails

internal data class DumbScenarioBriefUiState(
    val actions: List<DumbActionDetails>,
    /** The index of the action displayed in the brief. 0 when there is no actions. */
    val focusedIndex: Int,
    /**
     * What the screen displays: the focused action, or the gesture being recorded and then the recorded one, until its
     * action is focused. Null when there is nothing to display.
     */
    val visualization: DumbActionBriefVisualization?,
    val mode: DumbScenarioBriefMode,
    /** True if there is actions to copy, in this scenario or in the others. */
    val isCopyAvailable: Boolean,
)

internal enum class DumbScenarioBriefMode {
    IDLE,
    GESTURE_CAPTURE,
    /** An action is executed: the screen must be left to it. */
    ACTION_TESTING,
}

/** What a dumb action does on the screen. All positions are in screen coordinates. */
internal sealed interface DumbActionBriefVisualization {
    data class Click(val position: PointF, val pressDurationMs: Long) : DumbActionBriefVisualization
    data class Gesture(val description: GestureDescription) : DumbActionBriefVisualization
    data class Pause(val durationMs: Long) : DumbActionBriefVisualization
}
