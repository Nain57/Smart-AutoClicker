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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.navigation

import com.buzbuz.smartautoclicker.core.common.navigation.navigator.SmartConfigNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.MainMenuDestination

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class SmartConfigNavigatorImpl @Inject constructor(
    private val backStack: OverlayBackStack,
    private val editionRepository: EditionRepository,
) : SmartConfigNavigator {

    private val _overMainMenuClosed: MutableSharedFlow<Unit> = MutableSharedFlow(extraBufferCapacity = 1)
    /** Emits when the overlays above the main menu have been closed: the edition they were doing must be cancelled. */
    val overMainMenuClosed: SharedFlow<Unit> = _overMainMenuClosed

    override fun showMainMenu(onStopClicked: () -> Unit) {
        backStack.push(MainMenuDestination(onStopClicked))
    }

    override fun isEditingScenario(): Boolean =
        editionRepository.isEditionRunning()

    override fun closeOverMainMenu() {
        val isEditing = isEditingScenario()
        if (backStack.popUpTo { it is MainMenuDestination } && isEditing) _overMainMenuClosed.tryEmit(Unit)
    }

    override fun onMediaProjectionLost() {
        closeOverMainMenu()
    }
}
