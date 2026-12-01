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
package com.buzbuz.smartautoclicker.feature.launcher.ui.overlay

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntriesBuilder
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.entry
import com.buzbuz.smartautoclicker.feature.launcher.ui.overlay.picker.ScenarioPickerDestination
import com.buzbuz.smartautoclicker.feature.launcher.ui.overlay.picker.ScenarioPickerScreen

import javax.inject.Inject

/** The UI of the overlay destinations of the launcher. */
internal class LauncherOverlayEntries @Inject constructor(
    private val backStack: OverlayBackStack,
) : OverlayEntries {

    override fun OverlayEntriesBuilder.register() {
        entry<ScenarioPickerDestination> { destination ->
            ScenarioPickerScreen(backStack = backStack, destination = destination)
        }
    }
}
