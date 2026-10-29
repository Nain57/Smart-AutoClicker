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
package com.buzbuz.smartautoclicker.feature.tutorial.ui

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayEntriesBuilder
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.entry
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.feature.tutorial.ui.dialogs.StopWithVolumeDownTipDestination
import com.buzbuz.smartautoclicker.feature.tutorial.ui.dialogs.StopWithVolumeDownTipScreen
import com.buzbuz.smartautoclicker.feature.tutorial.ui.overlay.TutorialSpotlightDestination
import com.buzbuz.smartautoclicker.feature.tutorial.ui.overlay.TutorialSpotlightScreen
import com.buzbuz.smartautoclicker.feature.tutorial.ui.slideshow.TutorialSlideshowDestination
import com.buzbuz.smartautoclicker.feature.tutorial.ui.slideshow.TutorialSlideshowScreen

import javax.inject.Inject

/** The UI of the overlay destinations of the tutorial. */
internal class TutorialOverlayEntries @Inject constructor(
    private val backStack: OverlayBackStack,
    private val tutorialRepository: TutorialRepository,
) : OverlayEntries {

    override fun OverlayEntriesBuilder.register() {
        entry<StopWithVolumeDownTipDestination> { destination ->
            StopWithVolumeDownTipScreen(
                onDismissed = { dontShowAgain ->
                    if (dontShowAgain) tutorialRepository.dontShowTipAgain(Tip.STOP_WITH_VOLUME_DOWN)
                    backStack.pop()
                    destination.onDismissed()
                },
            )
        }
        entry<TutorialSlideshowDestination> { destination ->
            TutorialSlideshowScreen(
                onDismissed = {
                    backStack.pop()
                    destination.onDismissed()
                },
            )
        }
        entry<TutorialSpotlightDestination> {
            TutorialSpotlightScreen()
        }
    }
}
