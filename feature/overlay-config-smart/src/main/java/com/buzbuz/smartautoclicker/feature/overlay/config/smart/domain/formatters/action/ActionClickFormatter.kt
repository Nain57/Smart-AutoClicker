/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action

import android.content.Context
import androidx.annotation.DrawableRes
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.ui.utils.formatDuration
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R


@DrawableRes
internal fun getClickIconRes(): Int =
    R.drawable.ic_action_click

internal fun Click.getDescription(context: Context, parent: Event?, inError: Boolean): String {
    if (inError) return context.getString(R.string.item_error_action_invalid_generic)

    if (position is Position.Condition) {
        val condition = parent?.conditions?.find { it.id == getClickOnConditionId() }
        return if (condition != null) {
            context.getString(
                R.string.item_click_details_on_condition,
                formatDuration(pressDuration ?: 1),
                condition.name,
            )
        } else {
            context.getString(
                R.string.item_click_details_on_condition_unknown,
                formatDuration(pressDuration ?: 1),
            )
        }
    }

    return context.getString(
        R.string.item_click_details_at_position,
        formatDuration(pressDuration!!),
    )
}