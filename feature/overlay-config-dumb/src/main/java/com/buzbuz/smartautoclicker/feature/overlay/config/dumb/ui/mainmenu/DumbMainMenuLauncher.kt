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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.mainmenu

import androidx.annotation.MainThread

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository

import javax.inject.Inject
import javax.inject.Singleton

/** Entry point of the dumb scenario overlay UI, for the service: the destinations stay internal to this module. */
@Singleton
class DumbMainMenuLauncher @Inject internal constructor(
    private val backStack: OverlayBackStack,
    private val dumbEditionRepository: DumbEditionRepository,
) {

    /** @param onStopClicked called when the user stops the scenario from the menu. */
    @MainThread
    fun showMainMenu(onStopClicked: () -> Unit) {
        backStack.push(DumbMainMenuDestination(onStopClicked))
    }

    /** @return true if the user is editing the scenario: closing the overlays above the main menu loses changes. */
    @MainThread
    fun isEditingScenario(): Boolean =
        dumbEditionRepository.editedDumbScenario.value != null

    /**
     * Go back to the main menu, closing everything above it and cancelling the current scenario edition, if any. Nothing
     * is done if the main menu is not displayed.
     */
    @MainThread
    fun closeOverMainMenu() {
        val isEditing = isEditingScenario()
        if (backStack.popUpTo { it is DumbMainMenuDestination } && isEditing) dumbEditionRepository.stopEdition()
    }
}
