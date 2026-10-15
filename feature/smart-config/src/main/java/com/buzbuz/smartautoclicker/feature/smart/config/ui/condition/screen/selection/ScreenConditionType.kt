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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.selection

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.feature.smart.config.R

/** The types of screen condition the user can create, in their display order. */
enum class ScreenConditionType(
    @field:StringRes val title: Int,
    @field:StringRes val description: Int,
    @field:DrawableRes val icon: Int,
    val monitoredViewType: MonitoredViewType,
) {
    COLOR(
        title = R.string.item_color_condition_title,
        description = R.string.item_color_condition_desc,
        icon = R.drawable.ic_color_condition,
        monitoredViewType = MonitoredViewType.SCREEN_CONDITION_TYPE_SELECTION_COLOR,
    ),
    IMAGE(
        title = R.string.item_image_condition_title,
        description = R.string.item_image_condition_desc,
        icon = R.drawable.ic_image_condition,
        monitoredViewType = MonitoredViewType.SCREEN_CONDITION_TYPE_SELECTION_IMAGE,
    ),
    NUMBER(
        title = R.string.item_number_condition_title,
        description = R.string.item_number_condition_desc,
        icon = R.drawable.ic_number_condition,
        monitoredViewType = MonitoredViewType.SCREEN_CONDITION_TYPE_SELECTION_NUMBER,
    ),
    TEXT(
        title = R.string.item_text_condition_title,
        description = R.string.item_text_condition_desc,
        icon = R.drawable.ic_text_condition,
        monitoredViewType = MonitoredViewType.SCREEN_CONDITION_TYPE_SELECTION_TEXT,
    ),
}
