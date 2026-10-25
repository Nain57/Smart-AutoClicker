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
package com.buzbuz.smartautoclicker.feature.smart.config.domain.model.action

import android.graphics.PointF
import androidx.annotation.DrawableRes
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureDescription
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.condition.ScreenConditionVisualization

/** What an action does on the screen. All positions are in screen coordinates. */
sealed interface ActionBriefVisualization {

    /**
     * @param position where the click is made. Null when clicking on a condition, or on a position read from a counter.
     * @param condition the condition clicked on, if any. Displayed at the center of the screen, with the click.
     */
    data class Click(
        val position: PointF?,
        val pressDurationMs: Long,
        val condition: ScreenConditionVisualization? = null,
    ) : ActionBriefVisualization

    data class Gesture(val description: GestureDescription) : ActionBriefVisualization

    data class Pause(val durationMs: Long) : ActionBriefVisualization

    /** For the actions without any visual effect on the screen. */
    data class Icon(@param:DrawableRes val icon: Int) : ActionBriefVisualization
}