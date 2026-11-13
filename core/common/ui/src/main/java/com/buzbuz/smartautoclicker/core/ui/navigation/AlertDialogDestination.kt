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
package com.buzbuz.smartautoclicker.core.ui.navigation

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.AlertDestination

/**
 * An alert with a [title], a [message] and up to two buttons, the overlay equivalent of MaterialAlertDialogBuilder.
 *
 * The alert is popped before calling the action of the button: the action can navigate.
 * The overlay windows are not restored after a process death, holding the actions in the destination is safe.
 *
 * @param onBack called when the alert is closed with back. Defaults to the action of the [dismissButton], if any.
 */
class AlertDialogDestination(
    @param:StringRes val title: Int,
    val message: AlertDialogMessage,
    val confirmButton: AlertDialogButton,
    val dismissButton: AlertDialogButton? = null,
    val onBack: () -> Unit = dismissButton?.onClick ?: {},
) : AlertDestination {

    constructor(
        @StringRes title: Int,
        @StringRes message: Int,
        confirmButton: AlertDialogButton,
        dismissButton: AlertDialogButton? = null,
        onBack: () -> Unit = dismissButton?.onClick ?: {},
    ) : this(title, AlertDialogMessage.Text(message), confirmButton, dismissButton, onBack)
}

sealed interface AlertDialogMessage {

    class Text(@param:StringRes val text: Int) : AlertDialogMessage

    /** The [quantity] is also the only format argument of the plural. */
    class Plural(@param:PluralsRes val plural: Int, val quantity: Int) : AlertDialogMessage
}

class AlertDialogButton(
    @param:StringRes val text: Int,
    val onClick: () -> Unit = {},
)
