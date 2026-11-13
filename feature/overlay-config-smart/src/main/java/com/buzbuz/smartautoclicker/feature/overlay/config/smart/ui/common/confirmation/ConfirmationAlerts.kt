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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogButton
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogDestination
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogMessage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

internal fun OverlayBackStack.pushCloseWithoutSavingAlert(onConfirmed: () -> Unit): Unit =
    pushConfirmationAlert(R.string.warning_dialog_message_close_without_saving, onConfirmed)

internal fun OverlayBackStack.pushDeleteEventWithAssociatedActionsAlert(onConfirmed: () -> Unit): Unit =
    pushConfirmationAlert(R.string.warning_dialog_message_event_delete_associated_action, onConfirmed)

internal fun OverlayBackStack.pushDeleteEventGroupWithAssociatedActionsAlert(onConfirmed: () -> Unit): Unit =
    pushConfirmationAlert(R.string.warning_dialog_message_event_group_delete_associated_action, onConfirmed)

internal fun OverlayBackStack.pushDeleteEventGroupWithEventsAlert(eventCount: Int, onConfirmed: () -> Unit): Unit =
    pushConfirmationAlert(
        message = AlertDialogMessage.Plural(R.plurals.warning_dialog_message_event_group_delete_events, eventCount),
        onConfirmed = onConfirmed,
    )

internal fun OverlayBackStack.pushDeleteConditionWithAssociatedActionsAlert(onConfirmed: () -> Unit): Unit =
    pushConfirmationAlert(R.string.warning_dialog_message_condition_delete_associated_action, onConfirmed)

private fun OverlayBackStack.pushConfirmationAlert(@StringRes message: Int, onConfirmed: () -> Unit): Unit =
    pushConfirmationAlert(AlertDialogMessage.Text(message), onConfirmed)

private fun OverlayBackStack.pushConfirmationAlert(message: AlertDialogMessage, onConfirmed: () -> Unit) {
    push(
        AlertDialogDestination(
            title = R.string.dialog_overlay_title_warning,
            message = message,
            confirmButton = AlertDialogButton(android.R.string.ok, onConfirmed),
            dismissButton = AlertDialogButton(android.R.string.cancel),
        )
    )
}
