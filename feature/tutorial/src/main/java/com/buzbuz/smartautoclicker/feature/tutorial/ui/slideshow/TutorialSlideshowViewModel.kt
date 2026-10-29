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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.slideshow

import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialSlideshow

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import javax.inject.Inject

/** ViewModel for the [TutorialSlideshowScreen]. */
@OverlayViewModel
internal class TutorialSlideshowViewModel @Inject constructor(
    destination: OverlayDestination,
) : ViewModel() {

    private val args = destination as TutorialSlideshowDestination

    val uiState: StateFlow<TutorialSlideshowUiState> =
        MutableStateFlow(args.slideshow.toUiState()).asStateFlow()
}

private fun TutorialSlideshow.toUiState(): TutorialSlideshowUiState =
    TutorialSlideshowUiState(
        titleRes = nameRes,
        pages = slideshowItems.map { item ->
            TutorialSlideshowPageUiState(
                textRes = item.tutorialTextRes,
                imageRes = item.tutorialImage,
                imageWidth = item.tutorialImageFormat.widthDp.dp,
                imageHeight = item.tutorialImageFormat.heightDp.dp,
                imageMargin = item.tutorialImageFormat.marginDp.dp,
            )
        },
    )
