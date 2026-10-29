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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialSlideshow

internal data class TutorialSlideshowUiState(
    @field:StringRes val titleRes: Int,
    val pages: List<TutorialSlideshowPageUiState>,
)

internal data class TutorialSlideshowPageUiState(
    @field:StringRes val textRes: Int,
    @field:DrawableRes val imageRes: Int,
    val imageWidth: Dp,
    val imageHeight: Dp,
    val imageMargin: Dp,
)

internal fun TutorialSlideshow.toUiState(): TutorialSlideshowUiState =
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
