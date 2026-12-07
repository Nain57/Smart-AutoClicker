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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.navigation

import com.buzbuz.smartautoclicker.core.common.navigation.navigator.DumbConfigNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.mainmenu.DumbMainMenuDestination

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DumbConfigNavigatorImpl @Inject constructor(
    private val backStack: OverlayBackStack,
    private val dumbEditionRepository: DumbEditionRepository,
) : DumbConfigNavigator {

    override fun showMainMenu(onStopClicked: () -> Unit) {
        backStack.push(DumbMainMenuDestination(onStopClicked))
    }

    override fun isEditingScenario(): Boolean =
        dumbEditionRepository.editedDumbScenario.value != null

    override fun closeOverMainMenu() {
        val isEditing = isEditingScenario()
        if (backStack.popUpTo { it is DumbMainMenuDestination } && isEditing) dumbEditionRepository.stopEdition()
    }
}
