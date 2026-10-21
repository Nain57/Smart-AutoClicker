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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action

import android.util.Log

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.feature.smart.config.ui.action.pause.PauseDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.action.system.SystemActionDestination

/**
 * Start the edition of [action] and push its configuration dialog. The dialog upserts, deletes or dismisses the
 * edited action.
 *
 * @param startActionEdition starts the edition of the action, before its configuration.
 */
internal fun OverlayBackStack.pushActionConfig(action: Action, startActionEdition: (Action) -> Unit) {
    when (action) {
        is Pause -> {
            startActionEdition(action)
            push(PauseDestination)
        }

        is SystemAction -> {
            startActionEdition(action)
            push(SystemActionDestination)
        }

        // TODO: The other action config dialogs (ClickDialog, GestureDialog, IntentDialog...) are not migrated to the
        //  Compose overlays yet. Start the edition of the action and push its config dialog, as for the system action.
        //  The notification action requires the notification permission first.
        else -> Log.w(TAG, "Action configuration is not available yet for ${action.id}")
    }
}

private const val TAG = "ActionConfigNavigation"
