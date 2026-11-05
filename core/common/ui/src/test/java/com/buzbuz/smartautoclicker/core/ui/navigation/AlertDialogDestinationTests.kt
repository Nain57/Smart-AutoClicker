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

import org.junit.Assert.assertEquals
import org.junit.Test

class AlertDialogDestinationTests {

    @Test
    fun `back defaults to the action of the dismiss button`() {
        var dismissCount = 0
        val destination = AlertDialogDestination(
            title = android.R.string.dialog_alert_title,
            message = android.R.string.unknownName,
            confirmButton = AlertDialogButton(android.R.string.ok),
            dismissButton = AlertDialogButton(android.R.string.cancel) { dismissCount++ },
        )

        destination.onBack()

        assertEquals(1, dismissCount)
    }

    @Test
    fun `back action replaces the action of the dismiss button`() {
        var dismissCount = 0
        var backCount = 0
        val destination = AlertDialogDestination(
            title = android.R.string.dialog_alert_title,
            message = android.R.string.unknownName,
            confirmButton = AlertDialogButton(android.R.string.ok),
            dismissButton = AlertDialogButton(android.R.string.cancel) { dismissCount++ },
            onBack = { backCount++ },
        )

        destination.onBack()

        assertEquals(0, dismissCount)
        assertEquals(1, backCount)
    }
}
