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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getChangeCounterIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getClickIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getGestureIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getIntentIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getNotificationIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getPauseIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getSetTextIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getSystemActionIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getToggleEventIconRes

/**
 * The types of action the user can create, in their display order.
 *
 * @param monitoredViewType the type of the choice view monitored by the tutorials, null if it is not.
 */
enum class ActionType(
    @field:StringRes val title: Int,
    @field:StringRes val description: Int,
    @field:DrawableRes val icon: Int,
    val monitoredViewType: MonitoredViewType? = null,
) {
    CLICK(
        title = R.string.item_click_title,
        description = R.string.item_click_desc,
        icon = getClickIconRes(),
        monitoredViewType = MonitoredViewType.ACTION_TYPE_DIALOG_CLICK_ACTION,
    ),
    GESTURE(
        title = R.string.item_gesture_title,
        description = R.string.item_gesture_desc,
        icon = getGestureIconRes(),
    ),
    PAUSE(
        title = R.string.item_pause_title,
        description = R.string.item_pause_desc,
        icon = getPauseIconRes(),
    ),
    SET_TEXT(
        title = R.string.item_set_text_title,
        description = R.string.item_set_text_desc,
        icon = getSetTextIconRes(),
    ),
    SYSTEM(
        title = R.string.item_system_action_title,
        description = R.string.item_system_action_desc,
        icon = getSystemActionIconRes(),
    ),
    CHANGE_COUNTER(
        title = R.string.item_change_counter_title,
        description = R.string.item_change_counter_desc,
        icon = getChangeCounterIconRes(),
        monitoredViewType = MonitoredViewType.ACTION_TYPE_DIALOG_COUNTER_ACTION,
    ),
    TOGGLE_EVENT(
        title = R.string.item_toggle_event_title,
        description = R.string.item_toggle_event_desc,
        icon = getToggleEventIconRes(),
        monitoredViewType = MonitoredViewType.ACTION_TYPE_DIALOG_TOGGLE_EVENT_ACTION,
    ),
    NOTIFICATION(
        title = R.string.item_notification_title,
        description = R.string.item_notification_desc,
        icon = getNotificationIconRes(),
    ),
    INTENT(
        title = R.string.item_intent_title,
        description = R.string.item_intent_desc,
        icon = getIntentIconRes(),
    ),
}
