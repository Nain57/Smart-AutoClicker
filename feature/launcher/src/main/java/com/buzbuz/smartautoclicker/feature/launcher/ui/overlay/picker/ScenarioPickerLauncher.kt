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
package com.buzbuz.smartautoclicker.feature.launcher.ui.overlay.picker

import androidx.annotation.MainThread

import com.buzbuz.smartautoclicker.core.base.ScenarioRef
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack

import javax.inject.Inject
import javax.inject.Singleton

/** Entry point of the overlay scenario picker, for the service: its destination stays internal to this module. */
@Singleton
class ScenarioPickerLauncher @Inject internal constructor(
    private val backStack: OverlayBackStack,
) {

    /**
     * Push the pick-only scenario list on the overlay back stack. It is popped before any callback is called, and at
     * most one of them is called: none if it is removed by someone else (back stack cleared...).
     *
     * @param currentScenario the scenario loaded in the overlay, highlighted in the list.
     * @param onPicked called with the scenario picked by the user, never [currentScenario].
     * @param onDismissed called when the list is closed without picking another scenario: back, close button, or
     * [currentScenario] picked.
     */
    @MainThread
    fun show(currentScenario: ScenarioRef, onPicked: (ScenarioRef) -> Unit, onDismissed: () -> Unit) {
        backStack.push(ScenarioPickerDestination(currentScenario, onPicked, onDismissed))
    }

    /** @return true if the picker is the top destination of the overlay back stack. */
    @MainThread
    fun isShown(): Boolean =
        backStack.topDestination.value is ScenarioPickerDestination
}
