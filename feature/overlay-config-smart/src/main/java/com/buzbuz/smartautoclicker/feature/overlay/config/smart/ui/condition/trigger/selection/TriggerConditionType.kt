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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.selection

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/** The types of trigger condition the user can create, in their display order. */
enum class TriggerConditionType(
    @field:StringRes val title: Int,
    @field:StringRes val description: Int,
    @field:DrawableRes val icon: Int,
    val monitoredViewType: MonitoredViewType,
) {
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
