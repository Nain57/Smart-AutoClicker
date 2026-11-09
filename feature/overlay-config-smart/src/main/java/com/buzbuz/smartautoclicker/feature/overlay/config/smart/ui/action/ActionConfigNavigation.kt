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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action

import android.content.Context

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionPostNotification
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.Notification
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SetText
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.changecounter.ChangeCounterDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click.ClickDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.GestureDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.IntentDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.notification.NotificationDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.pause.PauseDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.settext.SetTextDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.system.SystemActionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent.ToggleEventDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters.pushNotificationPermissionRequest

/**
 * Start the edition of [action] and push its configuration dialog. The dialog upserts, deletes or dismisses the
 * edited action.
 *
 * A notification requires the notification permission: if not granted, it is requested instead and the action isn't
 * edited, the user has to open it again once granted.
 *
 * @param startActionEdition starts the edition of the action, before its configuration.
 */
internal fun OverlayBackStack.pushActionConfig(
    context: Context,
    action: Action,
    startActionEdition: (Action) -> Unit,
) {
    when (action) {
        is ChangeCounter -> {
            startActionEdition(action)
            push(ChangeCounterDestination)
        }

        is Click -> {
            startActionEdition(action)
            push(ClickDestination)
        }

        is Gesture -> {
            startActionEdition(action)
            push(GestureDestination)
        }

        is Intent -> {
            startActionEdition(action)
            push(IntentDestination)
        }

        is Notification -> {
            if (!PermissionPostNotification().checkIfGranted(context)) {
                pushNotificationPermissionRequest(context)
                return
            }

            startActionEdition(action)
            push(NotificationDestination)
        }

        is Pause -> {
            startActionEdition(action)
            push(PauseDestination)
        }

        is SetText -> {
            startActionEdition(action)
            push(SetTextDestination)
        }

        is SystemAction -> {
            startActionEdition(action)
            push(SystemActionDestination)
        }

        is ToggleEvent -> {
            startActionEdition(action)
            push(ToggleEventDestination)
        }
    }
}
