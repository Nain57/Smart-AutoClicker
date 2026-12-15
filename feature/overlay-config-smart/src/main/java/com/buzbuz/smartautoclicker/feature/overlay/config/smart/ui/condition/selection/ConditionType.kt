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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R


interface ConditionType {
    val title: Int
    val description: Int
    val icon: Int
    val monitoredViewType: MonitoredViewType
}

/** The types of screen condition the user can create, in their display order. */
enum class ScreenConditionType(
    @field:StringRes override val title: Int,
    @field:StringRes override val description: Int,
    @field:DrawableRes override val icon: Int,
    override val monitoredViewType: MonitoredViewType,
) : ConditionType {

    COLOR(
        title = R.string.item_color_condition_title,
        description = R.string.item_color_condition_desc,
        icon = R.drawable.ic_condition_color,
        monitoredViewType = MonitoredViewType.SCREEN_CONDITION_TYPE_SELECTION_COLOR,
    ),
    IMAGE(
        title = R.string.item_image_condition_title,
        description = R.string.item_image_condition_desc,
        icon = R.drawable.ic_condition_image,
        monitoredViewType = MonitoredViewType.SCREEN_CONDITION_TYPE_SELECTION_IMAGE,
    ),
    NUMBER(
        title = R.string.item_number_condition_title,
        description = R.string.item_number_condition_desc,
        icon = R.drawable.ic_condition_number,
        monitoredViewType = MonitoredViewType.SCREEN_CONDITION_TYPE_SELECTION_NUMBER,
    ),
    TEXT(
        title = R.string.item_text_condition_title,
        description = R.string.item_text_condition_desc,
        icon = R.drawable.ic_condition_text,
        monitoredViewType = MonitoredViewType.SCREEN_CONDITION_TYPE_SELECTION_TEXT,
    ),
}

/** The types of trigger condition the user can create, in their display order. */
enum class TriggerConditionType(
    @field:StringRes override val title: Int,
    @field:StringRes override val description: Int,
    @field:DrawableRes override val icon: Int,
    override val monitoredViewType: MonitoredViewType,
): ConditionType {

    ON_BROADCAST_RECEIVED(
        title = R.string.item_broadcast_received_title,
        description = R.string.item_broadcast_received_desc,
        icon = R.drawable.ic_condition_broadcast_received,
        monitoredViewType = MonitoredViewType.TRIGGER_CONDITION_TYPE_ON_BROADCAST_RECEIVED,
    ),
    ON_COUNTER_REACHED(
        title = R.string.item_counter_reached_title,
        description = R.string.item_counter_reached_desc,
        icon = R.drawable.ic_condition_counter_reached,
        monitoredViewType = MonitoredViewType.TRIGGER_CONDITION_TYPE_ON_COUNTER_REACHED,
    ),
    ON_TIMER_REACHED(
        title = R.string.item_timer_reached_title,
        description = R.string.item_timer_reached_desc,
        icon = R.drawable.ic_condition_timer_reached,
        monitoredViewType = MonitoredViewType.TRIGGER_CONDITION_TYPE_ON_TIMER_REACHED,
    ),
}
