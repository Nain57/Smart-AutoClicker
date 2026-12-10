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

import android.content.res.Configuration

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.verticalScrollbar
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.tutorial.R

/**
 * The pages of a slideshow, filling the remaining height of the column, and the button navigating through them.
 *
 * @param onNextClicked called when the button is clicked, on the last page it should close the slideshow.
 */
@Composable
internal fun ColumnScope.TutorialSlideshowPager(
    pages: List<TutorialSlideshowPageUiState>,
    pagerState: PagerState,
    onNextClicked: () -> Unit,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    HorizontalPager(
        state = pagerState,
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        verticalAlignment = Alignment.Top,
    ) { pageIndex ->
        TutorialSlideshowPage(page = pages[pageIndex])
    }

    TextButton(
        onClick = onNextClicked,
        modifier = Modifier
            .padding(
                horizontal = KlickrTheme.spacing.xxl,
                vertical = if (isLandscape) KlickrTheme.spacing.s else KlickrTheme.spacing.xl,
            )
            .then(
                if (isLandscape) Modifier.width(LANDSCAPE_BUTTON_WIDTH).align(Alignment.CenterHorizontally)
                else Modifier.fillMaxWidth()
            ),
    ) {
        Text(
            text = stringResource(
                if (pagerState.isLastPage()) R.string.button_text_tutorial_close
                else R.string.button_text_tutorial_next
            ),
        )
    }
}

@Composable
private fun TutorialSlideshowPage(page: TutorialSlideshowPageUiState, modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScrollbar(scrollState, MaterialTheme.colorScheme.outline)
            .verticalScroll(scrollState)
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(modifier = Modifier.padding(top = PAGE_ITEMS_SPACING)) {
            Image(
                painter = painterResource(page.imageRes),
                contentDescription = null,
                modifier = Modifier
                    .padding(page.imageMargin)
                    .size(width = page.imageWidth, height = page.imageHeight),
                contentScale = ContentScale.Fit,
            )
        }

        Text(
            text = stringResource(page.textRes),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = PAGE_ITEMS_SPACING, start = KlickrTheme.spacing.l, end = KlickrTheme.spacing.l),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

internal fun PagerState.isLastPage(): Boolean =
    currentPage == pageCount - 1

@ComponentPreviews
@Composable
private fun TutorialSlideshowPagerPreview() {
    val pages = listOf(
        TutorialSlideshowPageUiState(
            textRes = R.string.tutorial_slideshow_image_condition_area_step_1_text,
            imageRes = R.drawable.tutorial_instructions_capture_sizing,
            imageWidth = 256.dp,
            imageHeight = 128.dp,
            imageMargin = 0.dp,
        ),
    )

    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(modifier = Modifier.width(360.dp).height(500.dp)) {
                TutorialSlideshowPager(
                    pages = pages,
                    pagerState = rememberPagerState { pages.size },
                    onNextClicked = {},
                )
            }
        }
    }
}

/** Same as the View based page margins. */
private val PAGE_ITEMS_SPACING = 36.dp
/** Same as the View based landscape button minimum width. */
private val LANDSCAPE_BUTTON_WIDTH = 240.dp
