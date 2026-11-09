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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection

import android.content.Context

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.EditedDumbActionsBuilder

/** The types of dumb action the user can create, in their display order. */
enum class DumbActionType(
    @field:StringRes val title: Int,
    @field:StringRes val description: Int,
    @field:DrawableRes val icon: Int,
) {
    CLICK(
        title = R.string.item_title_dumb_click,
        description = R.string.item_desc_dumb_click,
        icon = R.drawable.ic_action_click,
    ),
    GESTURE(
        title = R.string.item_title_dumb_gesture,
        description = R.string.item_desc_dumb_gesture,
        icon = R.drawable.ic_action_gesture,
    ),
    PAUSE(
        title = R.string.item_title_dumb_pause,
        description = R.string.item_desc_dumb_pause,
        icon = R.drawable.ic_action_pause,
    ),
}

/** Creates a new dumb action of [type] with the default values. It is not added to the edited scenario. */
internal fun EditedDumbActionsBuilder.createNewDumbAction(context: Context, type: DumbActionType): DumbAction =
    when (type) {
        DumbActionType.CLICK -> createNewDumbClick(context)
        DumbActionType.GESTURE -> createNewDumbGesture(context)
        DumbActionType.PAUSE -> createNewDumbPause(context)
    }
