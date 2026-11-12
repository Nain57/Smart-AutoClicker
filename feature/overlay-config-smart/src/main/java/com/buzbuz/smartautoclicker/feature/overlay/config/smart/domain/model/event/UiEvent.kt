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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

data class UiEvent(
    val event: Event,
    val name: String,
    val conditionsCountText: String,
    val actionsCountText: String,
    @field:StringRes val enabledOnStartTextRes: Int,
    @field:DrawableRes val enabledOnStartIconRes: Int,
    val haveError: Boolean,
)

fun Event.toUiEvent(inError: Boolean): UiEvent {
    @StringRes val enabledOnStartTextRes: Int
    @DrawableRes val enabledOnStartIconRes: Int
    if (enabledOnStart) {
        enabledOnStartTextRes = R.string.item_event_desc_enabled_children
        enabledOnStartIconRes = R.drawable.ds_ic_confirm
    } else {
        enabledOnStartTextRes = R.string.item_event_desc_disabled_children
        enabledOnStartIconRes = R.drawable.ds_ic_cancel
    }

    return UiEvent(
        event = this,
        name = name,
        conditionsCountText = conditions.size.toString(),
        actionsCountText = actions.size.toString(),
        enabledOnStartTextRes = enabledOnStartTextRes,
        enabledOnStartIconRes = enabledOnStartIconRes,
        haveError = inError,
    )
}
