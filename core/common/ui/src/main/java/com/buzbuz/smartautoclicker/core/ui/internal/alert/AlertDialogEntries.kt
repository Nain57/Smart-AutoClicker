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
package com.buzbuz.smartautoclicker.core.ui.internal.alert

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntriesBuilder
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.entry
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogButton
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogDestination
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogMessage

import javax.inject.Inject

internal class AlertDialogEntries @Inject constructor(
    private val backStack: OverlayBackStack,
) : OverlayEntries {

    override fun OverlayEntriesBuilder.register() {
        entry<AlertDialogDestination> { destination ->
            BackHandler { closeAlert(destination.onBack) }

            AlertDialogContent(
                title = stringResource(destination.title),
                text = when (val message = destination.message) {
                    is AlertDialogMessage.Text -> stringResource(message.text)
                    is AlertDialogMessage.Plural -> pluralStringResource(message.plural, message.quantity, message.quantity)
                },
                confirmButton = { AlertButton(destination.confirmButton) },
                dismissButton = destination.dismissButton?.let { button -> { AlertButton(button) } },
            )
        }
    }

    @Composable
    private fun AlertButton(button: AlertDialogButton) {
        TextButton(onClick = dropUnlessResumed { closeAlert(button.onClick) }) {
            Text(text = stringResource(button.text))
        }
    }

    /** Only called while the alert is RESUMED: it is the top of the back stack. */
    private fun closeAlert(action: () -> Unit) {
        backStack.pop()
        action()
    }
}
