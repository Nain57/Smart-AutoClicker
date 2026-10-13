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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.mainmenu

import androidx.annotation.MainThread

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

import javax.inject.Inject
import javax.inject.Singleton

/** Entry point of the smart scenario overlay UI, for the service: the destinations stay internal to this module. */
@Singleton
class SmartMainMenuLauncher @Inject internal constructor(
    private val backStack: OverlayBackStack,
) {

    private val _mediaProjectionLost: MutableSharedFlow<Unit> = MutableSharedFlow(extraBufferCapacity = 1)
    /** Emits when the overlays above the main menu have been closed because the media projection was lost. */
    internal val mediaProjectionLost: SharedFlow<Unit> = _mediaProjectionLost

    /** @param onStopClicked called when the user stops the scenario from the menu. */
    @MainThread
    fun showMainMenu(onStopClicked: () -> Unit) {
        backStack.push(MainMenuDestination(onStopClicked))
    }

    /** Go back to the main menu, cancelling the current scenario edition. Nothing is done if it is not displayed. */
    @MainThread
    fun onMediaProjectionLost() {
        if (backStack.popUpTo { it is MainMenuDestination }) _mediaProjectionLost.tryEmit(Unit)
    }
}
