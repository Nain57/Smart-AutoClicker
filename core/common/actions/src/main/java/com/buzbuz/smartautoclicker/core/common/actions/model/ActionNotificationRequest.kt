/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.common.actions.model

import android.app.NotificationManager

import com.buzbuz.smartautoclicker.core.common.actions.AndroidActionExecutor

/**
 * A notification to be posted by [AndroidActionExecutor.postNotification].
 *
 * The notifications of a same event are grouped together under a summary notification.
 *
 * @param actionId the identifier of the action posting the notification. A new notification from the same action
 * replaces the previous one.
 * @param eventId the identifier of the event of the action, defining the notification group.
 * @param title the title of the notification.
 * @param message the text content of the notification.
 * @param groupName the name of the notification group, displayed as the title of the summary notification.
 * @param importance the importance of the notification, defining the channel it is posted on. Must be one of
 * [NotificationManager.IMPORTANCE_LOW], [NotificationManager.IMPORTANCE_DEFAULT] or
 * [NotificationManager.IMPORTANCE_HIGH], the notification is dropped otherwise.
 */
data class ActionNotificationRequest(
    val actionId: Long,
    val eventId: Long,
    val title: String,
    val message: String,
    val groupName: String,
    val importance: Int,
)