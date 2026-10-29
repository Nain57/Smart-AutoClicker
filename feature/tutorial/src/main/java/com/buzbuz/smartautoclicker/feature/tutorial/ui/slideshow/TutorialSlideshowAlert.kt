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

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.AlertDestination
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialSlideshow

import kotlinx.coroutines.launch

/**
 * Displays the pages of a tutorial slideshow, one at a time.
 *
 * The overlay windows are not restored after a process death, holding [onDismissed] in the destination is safe.
 *
 * @param slideshow the slideshow to display, with only the pages to display.
 */
internal class TutorialSlideshowDestination(
    val slideshow: TutorialSlideshow,
    val onDismissed: () -> Unit,
) : AlertDestination

/**
 * @param onDismissed called when the slideshow is closed, with the button or with back. Only called while RESUMED:
 *                    the slideshow is the top of the back stack.
 */
@Composable
internal fun TutorialSlideshowScreen(
    onDismissed: () -> Unit,
    viewModel: TutorialSlideshowViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState { uiState.pages.size }
    val coroutineScope = rememberCoroutineScope()

    BackHandler(onBack = onDismissed)

    TutorialSlideshowAlert(
        uiState = uiState,
        pagerState = pagerState,
        onNextClicked = dropUnlessResumed {
            if (pagerState.isLastPage()) onDismissed()
            else coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        },
    )
}

@Composable
internal fun TutorialSlideshowAlert(
    uiState: TutorialSlideshowUiState,
    pagerState: PagerState,
    onNextClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Text(
            text = stringResource(uiState.titleRes),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = KlickrTheme.spacing.l,
                    vertical = if (isLandscape) KlickrTheme.spacing.s else KlickrTheme.spacing.xl,
                ),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = if (isLandscape) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )

        HorizontalDivider(modifier = Modifier.padding(bottom = if (isLandscape) 0.dp else KlickrTheme.spacing.l))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.Top,
        ) { pageIndex ->
            TutorialSlideshowPage(page = uiState.pages[pageIndex])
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
}

@Composable
private fun TutorialSlideshowPage(page: TutorialSlideshowPageUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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

private fun PagerState.isLastPage(): Boolean =
    currentPage == pageCount - 1

@ComponentPreviews
@Composable
private fun TutorialSlideshowAlertPreview() {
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
        TutorialSlideshowAlert(
            uiState = uiState,
            pagerState = rememberPagerState { uiState.pages.size },
            onNextClicked = {},
            modifier = Modifier
                .width(360.dp)
                .height(600.dp),
        )
    }
}

/** Same as the View based page margins. */
private val PAGE_ITEMS_SPACING = 36.dp
/** Same as the View based landscape button minimum width. */
private val LANDSCAPE_BUTTON_WIDTH = 240.dp
