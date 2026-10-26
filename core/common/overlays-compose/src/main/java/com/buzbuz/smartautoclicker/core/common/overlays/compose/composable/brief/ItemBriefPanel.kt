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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.brief

import android.content.res.Configuration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.R as OverlaysR
import com.buzbuz.smartautoclicker.core.ui.R as UiR

/**
 * The panel of [ItemBriefScreenOverlay], showing one item at a time. Displayed at the bottom of the screen in portrait,
 * on its left in landscape.
 */
@Composable
internal fun BoxScope.ItemBriefPanel(
    visible: Boolean,
    isLandscape: Boolean,
    pagerState: PagerState,
    emptyText: String,
    itemKey: (index: Int) -> Any,
    onMovePreviousClicked: () -> Unit,
    onMoveNextClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onPlayClicked: () -> Unit,
    onIndexClicked: () -> Unit,
    itemContent: @Composable (index: Int) -> Unit,
) {
    val controls = ItemBriefControlsState(
        currentIndex = pagerState.currentPage,
        itemCount = pagerState.pageCount,
        onMovePreviousClicked = onMovePreviousClicked,
        onMoveNextClicked = onMoveNextClicked,
        onDeleteClicked = onDeleteClicked,
        onPlayClicked = onPlayClicked,
        onIndexClicked = onIndexClicked,
    )

    if (isLandscape) {
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.CenterStart),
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

                BoxWithConstraints(modifier = Modifier.width(ItemSizeLandscape).fillMaxHeight()) {
                    if (pagerState.pageCount == 0) {
                        EmptyItemBrief(
                            text = emptyText,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .height(ItemSizeLandscape),
                        )
                        return@BoxWithConstraints
                    }

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        pageSize = PageSize.Fixed(ItemSizeLandscape),
                        contentPadding = PaddingValues(vertical = ((maxHeight - ItemSizeLandscape) / 2).coerceAtLeast(0.dp)),
                        pageSpacing = KlickrTheme.spacing.s,
                        key = itemKey,
                    ) { page ->
                        itemContent(page)
                    }
                }
            }
        }
    } else {
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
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
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ItemHeightPortrait),
                        contentPadding = PaddingValues(horizontal = KlickrTheme.spacing.xl),
                        pageSpacing = KlickrTheme.spacing.s,
                        key = itemKey,
                    ) { page ->
                        itemContent(page)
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

private class ItemBriefControlsState(
    val currentIndex: Int,
    val itemCount: Int,
    val onMovePreviousClicked: () -> Unit,
    val onMoveNextClicked: () -> Unit,
    val onDeleteClicked: () -> Unit,
    val onPlayClicked: () -> Unit,
    val onIndexClicked: () -> Unit,
) {
    val haveItems: Boolean = itemCount > 0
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
            icon = if (isLandscape) UiR.drawable.ic_move_up else UiR.drawable.ic_move_left,
            onClick = controls.onMovePreviousClicked,
            enabled = controls.canMovePrevious,
        )
        ControlButton(UiR.drawable.ic_delete, controls.onDeleteClicked, enabled = controls.haveItems)
        ItemIndexCard(controls = controls, isLandscape = isLandscape, modifier = indexModifier)
        ControlButton(UiR.drawable.ic_play_arrow, controls.onPlayClicked, enabled = controls.haveItems)
        ControlButton(
            icon = if (isLandscape) UiR.drawable.ic_move_down else UiR.drawable.ic_move_right,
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
private fun ControlButton(icon: Int, onClick: () -> Unit, enabled: Boolean) {
    ActionIconButton(
        icon = icon,
        contentDescription = null,
        onClick = onClick,
        style = IconButtonStyle.FilledTonal,
        enabled = enabled,
    )
}

@Composable
private fun ItemIndexCard(controls: ItemBriefControlsState, isLandscape: Boolean, modifier: Modifier) {
    val text = stringResource(
        if (isLandscape) OverlaysR.string.item_brief_items_count_land else OverlaysR.string.item_brief_items_count_port,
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
private val ItemSizeLandscape: Dp = 124.dp

@ScreenPreviews
@Composable
private fun ItemBriefPanelPreview() {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    KlickrTheme(dynamicColor = false) {
        Box(modifier = Modifier.fillMaxSize().background(Color.LightGray)) {
            ItemBriefPanel(
                visible = true,
                isLandscape = isLandscape,
                pagerState = rememberPagerState(initialPage = 1) { 3 },
                emptyText = "No items",
                itemKey = { index -> index },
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
