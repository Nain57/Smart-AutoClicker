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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.util.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.ui.R

import kotlinx.coroutines.launch

import kotlin.math.absoluteValue

/**
 * The panel of [ItemBriefScreenOverlay], showing one item at a time. Displayed at the bottom of the screen in portrait,
 * on its left in landscape.
 *
 * The pager does not handle the swipes itself: the ones on the items are handled by the screen wide scrollable of
 * [ItemBriefScreenOverlay], as any other. A second scrollable on the same state would hand its fling over to the
 * screen one through nested scroll, blocking the next swipes on the items until the pager settles.
 */
@Composable
internal fun BoxScope.ItemBriefPanel(
    visible: Boolean,
    isLandscape: Boolean,
    landscapeItemSize: DpSize,
    portraitItemWidth: Dp,
    gaps: ItemBriefGaps?,
    pagerState: PagerState,
    emptyText: String,
    itemKey: (index: Int) -> Any,
    onPagerMeasured: (pageCount: Int) -> Unit,
    onMovePreviousClicked: () -> Unit,
    onMoveNextClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onPlayClicked: () -> Unit,
    onIndexClicked: () -> Unit,
    itemContent: @Composable (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    movePreviousButtonModifier: Modifier = Modifier,
    isPlayEnabled: (index: Int) -> Boolean = { true },
) {
    val controls = ItemBriefControlsState(
        currentIndex = pagerState.currentPage,
        itemCount = pagerState.pageCount,
        onMovePreviousClicked = onMovePreviousClicked,
        onMoveNextClicked = onMoveNextClicked,
        onDeleteClicked = onDeleteClicked,
        onPlayClicked = onPlayClicked,
        onIndexClicked = onIndexClicked,
        movePreviousButtonModifier = movePreviousButtonModifier,
        isPlayEnabled = isPlayEnabled,
    )

    if (isLandscape) {
        AnimatedVisibility(
            visible = visible,
            modifier = modifier.align(Alignment.CenterStart),
            enter = slideInHorizontally { width -> -width },
            exit = slideOutHorizontally { width -> -width },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(0f to Color.Black, 0.7f to FadeColor, 1f to Color.Transparent))
                    .padding(start = KlickrTheme.spacing.l, end = KlickrTheme.spacing.xxl),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                ItemBriefControls(controls = controls, isLandscape = true)

                BoxWithConstraints(modifier = Modifier.width(landscapeItemSize.width).fillMaxHeight()) {
                    if (pagerState.pageCount == 0) {
                        EmptyItemBrief(
                            text = emptyText,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .height(landscapeItemSize.height),
                        )
                        return@BoxWithConstraints
                    }

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize().reportMeasuredPageCount(pagerState, onPagerMeasured),
                        pageSize = PageSize.Fixed(landscapeItemSize.height),
                        contentPadding = PaddingValues(
                            vertical = ((maxHeight - landscapeItemSize.height) / 2).coerceAtLeast(0.dp),
                        ),
                        pageSpacing = gaps?.size ?: KlickrTheme.spacing.s,
                        userScrollEnabled = false,
                        key = itemKey,
                    ) { page ->
                        ItemBriefPage(pagerState, page, Orientation.Vertical, fadeUnfocused = true, itemContent)
                    }

                    gaps?.let {
                        ItemBriefGapsOverlay(pagerState, it, Orientation.Vertical, Modifier.matchParentSize())
                    }
                }
            }
        }
    } else {
        AnimatedVisibility(
            visible = visible,
            modifier = modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { height -> height },
            exit = slideOutVertically { height -> height },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(0f to Color.Transparent, 0.3f to FadeColor, 1f to Color.Black))
                    .padding(top = KlickrTheme.spacing.xxl, bottom = KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xl),
            ) {
                if (pagerState.pageCount == 0) {
                    EmptyItemBrief(
                        text = emptyText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ItemHeightPortrait)
                            .padding(horizontal = KlickrTheme.spacing.xl),
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(ItemHeightPortrait)) {
                        val defaultPadding = ItemPeekWidthPortrait + KlickrTheme.spacing.s
                        val horizontalPadding =
                            if (portraitItemWidth == Dp.Unspecified) defaultPadding
                            else ((maxWidth - portraitItemWidth) / 2).coerceAtLeast(defaultPadding)

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize().reportMeasuredPageCount(pagerState, onPagerMeasured),
                            contentPadding = PaddingValues(horizontal = horizontalPadding),
                            pageSpacing = gaps?.size ?: KlickrTheme.spacing.m,
                            userScrollEnabled = false,
                            key = itemKey,
                        ) { page ->
                            ItemBriefPage(
                                pagerState = pagerState,
                                page = page,
                                orientation = Orientation.Horizontal,
                                fadeUnfocused = gaps != null,
                                itemContent = itemContent,
                            )
                        }

                        gaps?.let {
                            ItemBriefGapsOverlay(pagerState, it, Orientation.Horizontal, Modifier.matchParentSize())
                        }
                    }
                }

                ItemBriefControls(
                    controls = controls,
                    isLandscape = false,
                    modifier = Modifier.padding(horizontal = KlickrTheme.spacing.s),
                )
            }
        }
    }
}

/**
 * Reports the page count the pager was measured with: its scroll bounds come from its last measure, an animated scroll
 * started before it measures a new page count stops at the previous last page.
 */
private fun Modifier.reportMeasuredPageCount(pagerState: PagerState, onMeasured: (pageCount: Int) -> Unit): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        onMeasured(pagerState.pageCount)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/** A page of the panel. Clicking an unfocused item scrolls to it, instead of reaching the item content. */
@Composable
private fun ItemBriefPage(
    pagerState: PagerState,
    page: Int,
    orientation: Orientation,
    fadeUnfocused: Boolean,
    itemContent: @Composable (index: Int) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .animatePageMove(pagerState, page, orientation, fadeUnfocused),
    ) {
        itemContent(page)

        if (page != pagerState.currentPage) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(interactionSource = null, indication = null) {
                        coroutineScope.launch { pagerState.animateScrollToPage(page) }
                    },
            )
        }
    }
}

/**
 * Slides the page from its previous position when its item is moved to an adjacent one, instead of snapping to its new
 * position. Further moves, such as the ones from the index dialog, are not animated.
 */
@Composable
private fun Modifier.animatePageMove(
    pagerState: PagerState,
    page: Int,
    orientation: Orientation,
    fadeUnfocused: Boolean,
): Modifier {
    val displayedPage = remember { Animatable(page.toFloat()) }
    LaunchedEffect(page) {
        if ((displayedPage.targetValue - page).absoluteValue == 1f) {
            displayedPage.animateTo(page.toFloat(), PageMoveAnimationSpec)
        } else {
            displayedPage.snapTo(page.toFloat())
        }
    }

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return graphicsLayer {
        val pageStride = pagerState.layoutInfo.pageSize + pagerState.layoutInfo.pageSpacing
        val translation = (displayedPage.value - page) * pageStride
        if (orientation == Orientation.Vertical) translationY = translation
        else translationX = if (isRtl) -translation else translation

        if (fadeUnfocused) {
            val distance = (displayedPage.value - pagerState.currentPage - pagerState.currentPageOffsetFraction)
                .absoluteValue
                .coerceAtMost(1f)
            alpha = lerp(1f, UnfocusedItemAlpha, distance)
        }
    }
}

private class ItemBriefControlsState(
    val currentIndex: Int,
    val itemCount: Int,
    val onMovePreviousClicked: () -> Unit,
    val onMoveNextClicked: () -> Unit,
    val onDeleteClicked: () -> Unit,
    val onPlayClicked: () -> Unit,
    val onIndexClicked: () -> Unit,
    val movePreviousButtonModifier: Modifier,
    isPlayEnabled: (index: Int) -> Boolean,
) {
    val haveItems: Boolean = itemCount > 0
    val canPlay: Boolean = haveItems && isPlayEnabled(currentIndex)
    val canMovePrevious: Boolean = haveItems && currentIndex > 0
    val canMoveNext: Boolean = haveItems && currentIndex < itemCount - 1
}

@Composable
private fun ItemBriefControls(
    controls: ItemBriefControlsState,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val buttons: @Composable (Modifier) -> Unit = { indexModifier ->
        ControlButton(
            icon = if (isLandscape) R.drawable.ds_ic_move_up else R.drawable.ds_ic_move_left,
            onClick = controls.onMovePreviousClicked,
            enabled = controls.canMovePrevious,
            modifier = controls.movePreviousButtonModifier,
        )
        ControlButton(R.drawable.ds_ic_delete, controls.onDeleteClicked, enabled = controls.haveItems)
        ItemIndexCard(controls = controls, isLandscape = isLandscape, modifier = indexModifier)
        ControlButton(R.drawable.ic_play_arrow, controls.onPlayClicked, enabled = controls.canPlay)
        ControlButton(
            icon = if (isLandscape) R.drawable.ds_ic_move_down else R.drawable.ds_ic_move_right,
            onClick = controls.onMoveNextClicked,
            enabled = controls.canMoveNext,
        )
    }

    if (isLandscape) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            buttons(Modifier.width(KlickrTheme.dimensions.minTouchTarget))
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            buttons(Modifier.weight(1f).height(KlickrTheme.dimensions.minTouchTarget))
        }
    }
}

@Composable
private fun ControlButton(icon: Int, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    ActionIconButton(
        icon = icon,
        contentDescription = null,
        onClick = onClick,
        modifier = modifier,
        style = IconButtonStyle.FilledTonal,
        enabled = enabled,
    )
}

@Composable
private fun ItemIndexCard(controls: ItemBriefControlsState, isLandscape: Boolean, modifier: Modifier) {
    val text = stringResource(
        if (isLandscape) R.string.item_brief_items_count_land else R.string.item_brief_items_count_port,
        if (controls.haveItems) controls.currentIndex + 1 else 0,
        controls.itemCount,
    )

    Card(
        onClick = controls.onIndexClicked,
        modifier = modifier,
        enabled = controls.itemCount > 1,
    ) {
        // In landscape, the card height is unbounded in the controls column: filling it would push the next buttons out.
        Box(
            modifier = Modifier
                .then(if (isLandscape) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                .padding(KlickrTheme.spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = if (isLandscape) 3 else 1,
            )
        }
    }
}

@Composable
private fun EmptyItemBrief(text: String, modifier: Modifier) {
    Card(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val FadeColor = Color(0x88000000)
private val ItemHeightPortrait: Dp = 80.dp
/** The width of the previous and next items visible on each side of the focused one in portrait. */
private val ItemPeekWidthPortrait: Dp = 40.dp
private const val UnfocusedItemAlpha = 0.5f
/** Same as the pager scroll to the focused item, for the moved item to stay in place while the pager follows it. */
private val PageMoveAnimationSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
internal val ItemSizeLandscape: DpSize = DpSize(124.dp, 124.dp)

@ScreenPreviews
@Composable
private fun ItemBriefPanelPreview() {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    KlickrTheme(dynamicColor = false) {
        Box(modifier = Modifier.fillMaxSize().background(Color.LightGray)) {
            ItemBriefPanel(
                visible = true,
                isLandscape = isLandscape,
                landscapeItemSize = ItemSizeLandscape,
                portraitItemWidth = Dp.Unspecified,
                gaps = null,
                pagerState = rememberPagerState(initialPage = 1) { 3 },
                emptyText = "No items",
                itemKey = { index -> index },
                onPagerMeasured = {},
                onMovePreviousClicked = {},
                onMoveNextClicked = {},
                onDeleteClicked = {},
                onPlayClicked = {},
                onIndexClicked = {},
                itemContent = { index ->
                    Card(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = "Item ${index + 1}")
                        }
                    }
                },
            )
        }
    }
}
