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
package com.buzbuz.smartautoclicker.core.common.navigation.navigator

import androidx.annotation.MainThread

/** Entry point of the smart scenario overlay UI, for the service: the destinations stay internal to their module. */
interface SmartConfigNavigator {

    /** @param onStopClicked called when the user stops the scenario from the menu. */
    @MainThread
    fun showMainMenu(onStopClicked: () -> Unit)

    /** @return true if the user is editing the scenario: closing the overlays above the main menu loses changes. */
    @MainThread
    fun isEditingScenario(): Boolean

    /**
     * Go back to the main menu, closing everything above it and cancelling the current scenario edition, if any. Nothing
     * is done if the main menu is not displayed.
     */
    @MainThread
    fun closeOverMainMenu()

    /** Go back to the main menu, cancelling the current scenario edition. Nothing is done if it is not displayed. */
    @MainThread
    fun onMediaProjectionLost()
}
