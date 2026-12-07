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
package com.buzbuz.smartautoclicker.feature.launcher.navigation

import com.buzbuz.smartautoclicker.core.base.ScenarioRef
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.ScenarioPickerNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.launcher.ui.overlay.picker.ScenarioPickerDestination

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ScenarioPickerNavigatorImpl @Inject constructor(
    private val backStack: OverlayBackStack,
) : ScenarioPickerNavigator {

    override fun show(currentScenario: ScenarioRef, onPicked: (ScenarioRef) -> Unit, onDismissed: () -> Unit) {
        backStack.push(ScenarioPickerDestination(currentScenario, onPicked, onDismissed))
    }

    override fun isShown(): Boolean =
        backStack.topDestination.value is ScenarioPickerDestination
}
