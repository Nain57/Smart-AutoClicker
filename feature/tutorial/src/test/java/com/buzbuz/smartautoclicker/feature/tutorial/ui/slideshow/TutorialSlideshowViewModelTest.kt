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

import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialSlideshow

import org.junit.Assert.assertEquals
import org.junit.Test

class TutorialSlideshowViewModelTest {

    @Test
    fun `slideshow name as title`() {
        val viewModel = createViewModel(slideshow(items = listOf(item(TutorialSlideshow.ImageFormat.ICON))))

        assertEquals(NAME_RES, viewModel.uiState.value.titleRes)
    }

    @Test
    fun `one page per slideshow item, in order`() {
        val viewModel = createViewModel(
            slideshow(
                items = listOf(
                    item(TutorialSlideshow.ImageFormat.ICON, textRes = 1, imageRes = 10),
                    item(TutorialSlideshow.ImageFormat.IMAGE_SQUARE, textRes = 2, imageRes = 20),
                ),
            ),
        )

        assertEquals(
            listOf(
                TutorialSlideshowPageUiState(
                    textRes = 1,
                    imageRes = 10,
                    imageWidth = 48.dp,
                    imageHeight = 48.dp,
                    imageMargin = 16.dp,
                ),
                TutorialSlideshowPageUiState(
                    textRes = 2,
                    imageRes = 20,
                    imageWidth = 128.dp,
                    imageHeight = 128.dp,
                    imageMargin = 0.dp,
                ),
            ),
            viewModel.uiState.value.pages,
        )
    }

    @Test
    fun `image size from the image format`() {
        TutorialSlideshow.ImageFormat.entries.forEach { format ->
            val page = createViewModel(slideshow(items = listOf(item(format)))).uiState.value.pages.single()

            assertEquals(format.widthDp.dp, page.imageWidth)
            assertEquals(format.heightDp.dp, page.imageHeight)
            assertEquals(format.marginDp.dp, page.imageMargin)
        }
    }

    private fun createViewModel(slideshow: TutorialSlideshow): TutorialSlideshowViewModel =
        TutorialSlideshowViewModel(TutorialSlideshowDestination(slideshow, onDismissed = {}))

    private fun slideshow(items: List<TutorialSlideshow.SlideshowItem>) =
        TutorialSlideshow(
            type = TutorialSlideshow.Type.ACTIONS_LIST,
            nameRes = NAME_RES,
            shortDescriptionRes = 0,
            slideshowItems = items,
        )

    private fun item(format: TutorialSlideshow.ImageFormat, textRes: Int = 1, imageRes: Int = 2) =
        TutorialSlideshow.SlideshowItem(
            tutorialTextRes = textRes,
            tutorialImage = imageRes,
            tutorialImageFormat = format,
        )
}

private const val NAME_RES = 42
