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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.ui.TutorialHeaderCard

import kotlinx.coroutines.launch

import kotlin.math.roundToInt

/**
 * Displays the pages of a tutorial slideshow in the tutorial activity, one at a time.
 *
 * @param onDismissed called when the button of the last page is clicked. Back is handled by the navigation.
 */
@Composable
internal fun TutorialSlideshowFullScreen(
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TutorialSlideshowFullScreenViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState { uiState.pages.size }
    val coroutineScope = rememberCoroutineScope()

    TutorialSlideshowFull(
        uiState = uiState,
        pagerState = pagerState,
        onNextClicked = dropUnlessResumed {
            if (pagerState.isLastPage()) onDismissed()
            else coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        },
        modifier = modifier,
    )
}

@Composable
internal fun TutorialSlideshowFull(
    uiState: TutorialSlideshowUiState,
    pagerState: PagerState,
    onNextClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val headerScrollConnection = remember { CollapsingHeaderScrollConnection() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(headerScrollConnection),
    ) {
        TutorialHeaderCard(
            titleRes = uiState.titleRes,
            iconRes = R.drawable.ic_tutorial_slideshow,
            modifier = Modifier
                .clipToBounds()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    headerScrollConnection.headerHeight = placeable.height
                    val offset = headerScrollConnection.offset.roundToInt()
                    layout(placeable.width, (placeable.height + offset).coerceAtLeast(0)) {
                        placeable.place(0, offset)
                    }
                }
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
        )

        TutorialSlideshowPager(
            pages = uiState.pages,
            pagerState = pagerState,
            onNextClicked = onNextClicked,
        )
    }
}

/**
 * Makes the header scroll with the page content: scrolling up hides it before the page scrolls, scrolling down
 * reveals it once the page is back at its top.
 */
private class CollapsingHeaderScrollConnection : NestedScrollConnection {

    /** Measured height of the header, in pixels. Written during the header measure pass. */
    var headerHeight: Int = 0

    /** Vertical offset of the header, from -[headerHeight] (hidden) to 0 (fully displayed). */
    var offset: Float by mutableFloatStateOf(0f)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0) consume(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0) consume(available.y) else Offset.Zero

    private fun consume(delta: Float): Offset {
        val newOffset = (offset + delta).coerceIn(-headerHeight.toFloat(), 0f)
        val consumed = newOffset - offset
        offset = newOffset
        return Offset(0f, consumed)
    }
}

@ScreenPreviews
@Composable
private fun TutorialSlideshowFullPreview() {
    val uiState = TutorialSlideshowUiState(
        titleRes = R.string.tutorial_category_root_name,
        pages = listOf(
            TutorialSlideshowPageUiState(
                textRes = R.string.tutorial_slideshow_image_condition_area_step_1_text,
                imageRes = R.drawable.tutorial_instructions_capture_sizing,
                imageWidth = 256.dp,
                imageHeight = 128.dp,
                imageMargin = 0.dp,
            ),
        ),
    )

    KlickrTheme(dynamicColor = false) {
        Surface {
            TutorialSlideshowFull(
                uiState = uiState,
                pagerState = rememberPagerState { uiState.pages.size },
                onNextClicked = {},
            )
        }
    }
}
