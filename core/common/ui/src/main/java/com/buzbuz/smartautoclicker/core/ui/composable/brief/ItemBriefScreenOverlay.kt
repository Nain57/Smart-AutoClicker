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
package com.buzbuz.smartautoclicker.core.ui.composable.brief

import android.content.res.Configuration

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.lifecycle.compose.LifecycleResumeEffect

import com.buzbuz.smartautoclicker.core.common.overlays.composable.ScreenOverlay

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first

import kotlin.time.Duration.Companion.seconds

/**
 * The brief of a list of items, displayed fullscreen below the menu: the [visualization] of the focused item on the
 * screen, and a panel showing the items one at a time, with the controls to reorder, delete and try them.
 *
 * Only usable in the content of a MenuDestination, as [ScreenOverlay]. Touching the screen shows the panel, which is
 * hidden after a few seconds without interaction while [isAutoHideEnabled].
 *
 * @param focusedIndex the index of the item displayed by the panel, it scrolls to it when it changes.
 * @param itemKey a stable key for the item at the index: the panel slides an item to its new position when it is moved.
 * @param onFocusedIndexChanged called once the user has scrolled the panel to another item.
 * @param onIndexClicked called when the position of the focused item is clicked, to move it at another position.
 * @param modifier applied to the fullscreen container of the visualization and the panel.
 * @param visible false to hide the brief, letting the touches reach the application below.
 * @param isPanelEnabled false to keep the panel hidden, such as while the screen touches are used to record a gesture.
 * @param isPlayEnabled false to disable the play button while the item at the index is focused, as it can't be tried.
 * @param visualization the focused item on the screen. Positions in it are screen positions.
 * @param landscapeItemSize the size of the items in the panel in landscape, square by default.
 * @param portraitItemWidth the width of the items in the panel in portrait, keeping the previous and next items close
 * to the focused one. Unspecified by default, for the items to fill the panel width minus a peek of their neighbours.
 * @param gaps the content displayed around the items in the panel, null for none. The unfocused items are dimmed when
 * it is set, in both orientations.
 * @param movePreviousButtonModifier applied to the button moving the focused item before the previous one.
 * @param itemContent the item at the index in the panel, filling the space given to it.
 */
@Composable
fun ItemBriefScreenOverlay(
    itemCount: Int,
    focusedIndex: Int,
    emptyText: String,
    itemKey: (index: Int) -> Any,
    onFocusedIndexChanged: (index: Int) -> Unit,
    onMoveClicked: (from: Int, to: Int) -> Unit,
    onDeleteClicked: (index: Int) -> Unit,
    onPlayClicked: (index: Int) -> Unit,
    onIndexClicked: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    isPanelEnabled: Boolean = true,
    isAutoHideEnabled: Boolean = true,
    isPlayEnabled: (index: Int) -> Boolean = { true },
    landscapeItemSize: DpSize = ItemSizeLandscape,
    portraitItemWidth: Dp = Dp.Unspecified,
    gaps: ItemBriefGaps? = null,
    movePreviousButtonModifier: Modifier = Modifier,
    visualization: @Composable () -> Unit,
    itemContent: @Composable (index: Int) -> Unit,
) {
    // The content of the ScreenOverlay is lost when the menu is hidden: the states are hoisted here
    val pagerState = rememberPagerState(initialPage = focusedIndex) { itemCount }
    val measuredPageCount = remember { mutableIntStateOf(-1) }
    var isPanelVisible by remember { mutableStateOf(true) }
    var panelShowRequests by remember { mutableIntStateOf(0) }
    val showPanel: () -> Unit = {
        isPanelVisible = true
        panelShowRequests++
    }

    LaunchedEffect(panelShowRequests, isAutoHideEnabled) {
        if (!isAutoHideEnabled) {
            isPanelVisible = true
            return@LaunchedEffect
        }

        // Swiping again during a fling keeps the scroll in progress: the delay starts once the last scroll is over.
        snapshotFlow { pagerState.isScrollInProgress }.collectLatest { isScrolling ->
            if (isScrolling) {
                isPanelVisible = true
                return@collectLatest
            }

            delay(PANEL_AUTO_HIDE_DELAY)
            isPanelVisible = false
        }
    }

    LaunchedEffect(isPanelEnabled) {
        if (isPanelEnabled) showPanel()
    }

    LifecycleResumeEffect(Unit) {
        showPanel()
        onPauseOrDispose { }
    }

    val currentOnFocusedIndexChanged by rememberUpdatedState(onFocusedIndexChanged)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .drop(1)
            .collect { page -> currentOnFocusedIndexChanged(page) }
    }

    LaunchedEffect(focusedIndex, itemCount) {
        if (focusedIndex !in 0 until itemCount || pagerState.settledPage == focusedIndex) return@LaunchedEffect

        // The pager is not composed while the panel is hidden, and is measured in the ScreenOverlay window: its scroll
        // bounds can still be the ones of the previous item count, stopping the scroll at the previous last item.
        if (measuredPageCount.intValue != itemCount) {
            showPanel()
            snapshotFlow { measuredPageCount.intValue }.first { it == itemCount }
        }
        pagerState.animateScrollToPage(focusedIndex)
    }

    // By default, the pager keeps displaying the item at the current page when it is moved, snapping all others to
    // their new positions. Keeping the current page instead lets the pages slide to their new positions, and the
    // pager then scrolls to the focused index.
    val previousItems = remember { PreviousItems(itemCount, itemKey) }
    SideEffect {
        val page = pagerState.currentPage
        if (itemCount == previousItems.count && page in 0 until itemCount && itemKey(page) != previousItems.key(page)) {
            pagerState.requestScrollToPage(page, pagerState.currentPageOffsetFraction)
        }
        previousItems.count = itemCount
        previousItems.key = itemKey
    }

    // The pager is in the ScreenOverlay composition, while its page count is updated by this one. Updating the item
    // lambdas from here too keeps them consistent with the page count, instead of lagging until the layer recomposes.
    val currentItemKey by rememberUpdatedState(itemKey)
    val currentItemContent by rememberUpdatedState(itemContent)
    val currentGaps by rememberUpdatedState(gaps)
    val currentIsPlayEnabled by rememberUpdatedState(isPlayEnabled)

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val panelAction: (action: (index: Int) -> Unit) -> Unit = { action ->
        showPanel()
        if (pagerState.currentPage in 0 until itemCount) action(pagerState.currentPage)
    }

    // Swipes anywhere on the screen scroll the panel, as the ones on the panel itself.
    val scrollOrientation = if (isLandscape) Orientation.Vertical else Orientation.Horizontal
    val scrollReverseDirection = ScrollableDefaults.reverseDirection(
        layoutDirection = LocalLayoutDirection.current,
        orientation = scrollOrientation,
        reverseScrolling = false,
    )
    val flingBehavior = PagerDefaults.flingBehavior(pagerState)

    ScreenOverlay(visible = visible) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .clickable(interactionSource = null, indication = null, onClick = showPanel)
                .scrollable(
                    state = pagerState,
                    orientation = scrollOrientation,
                    enabled = isPanelEnabled,
                    reverseDirection = scrollReverseDirection,
                    flingBehavior = flingBehavior,
                ),
        ) {
            visualization()

            ItemBriefPanel(
                visible = isPanelVisible && isPanelEnabled,
                isLandscape = isLandscape,
                landscapeItemSize = landscapeItemSize,
                portraitItemWidth = portraitItemWidth,
                gaps = currentGaps,
                pagerState = pagerState,
                emptyText = emptyText,
                itemKey = { index -> currentItemKey(index) },
                onPagerMeasured = { pageCount -> measuredPageCount.intValue = pageCount },
                onMovePreviousClicked = { panelAction { index -> onMoveClicked(index, index - 1) } },
                movePreviousButtonModifier = movePreviousButtonModifier,
                onMoveNextClicked = { panelAction { index -> onMoveClicked(index, index + 1) } },
                onDeleteClicked = { panelAction(onDeleteClicked) },
                onPlayClicked = { panelAction(onPlayClicked) },
                onIndexClicked = { panelAction(onIndexClicked) },
                itemContent = { index -> currentItemContent(index) },
                isPlayEnabled = { index -> currentIsPlayEnabled(index) },
            )
        }
    }
}

private class PreviousItems(var count: Int, var key: (index: Int) -> Any)

/** Same as the View based brief menus. */
private val PANEL_AUTO_HIDE_DELAY = 3.seconds
