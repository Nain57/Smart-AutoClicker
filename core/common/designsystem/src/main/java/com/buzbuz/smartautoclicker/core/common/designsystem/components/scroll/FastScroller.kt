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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/**
 * Draggable thumb on the end edge of a list, shown while the list can scroll. The thumb and the bubble next to it are
 * emphasized while the list scrolls.
 *
 * Must be drawn over the list, with the same size. It is hidden from accessibility, as the list is already scrollable.
 *
 * @param state the state of the scroller, created with the state of the list.
 * @param modifier should contain the padding to the visible part of the list, if it is drawn below system or app bars.
 * @param label the text of the bubble for the item at the given index, null to hide the bubble.
 */
@Composable
fun FastScroller(
    state: FastScrollerState,
    modifier: Modifier = Modifier,
    label: @Composable (itemIndex: Int) -> String? = { null },
) {
    if (!state.canScroll) return

    DisposableEffect(state) {
        onDispose { state.stopDrag() }
    }

    val isScrolling = state.isScrolling
    var isActive by remember(state) { mutableStateOf(isScrolling) }
    LaunchedEffect(isScrolling) {
        if (!isScrolling) delay(ActiveDurationAfterScroll)
        isActive = isScrolling
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().padding(vertical = TrackMargin)) {
        val travelPx = constraints.maxHeight - with(LocalDensity.current) { ThumbHeight.roundToPx() }
        if (travelPx <= 0) return@BoxWithConstraints

        val coroutineScope = rememberCoroutineScope()
        val draggableState = rememberDraggableState { deltaPx ->
            val target = state.drag(deltaPx / travelPx)
            coroutineScope.launch { state.scrollTo(target) }
        }

        FastScrollerContent(
            isActive = isActive || isScrolling,
            thumbOffset = { IntOffset(x = 0, y = (travelPx * state.progress).roundToInt()) },
            label = { label(state.labelItemIndex) },
            modifier = Modifier
                .systemGestureExclusion()
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Vertical,
                    startDragImmediately = true,
                    onDragStarted = {
                        val target = state.startDrag()
                        coroutineScope.launch { state.scrollTo(target) }
                    },
                    onDragStopped = { state.stopDrag() },
                ),
        )
    }
}

/** The [modifier] is applied to the thumb, the bubble only following its offset. */
@Composable
private fun BoxScope.FastScrollerContent(
    isActive: Boolean,
    thumbOffset: Density.() -> IntOffset,
    label: @Composable () -> String?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = isActive,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(thumbOffset)
            .padding(start = TouchZoneWidth, end = BubbleEndMargin),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(modifier = Modifier.height(ThumbHeight), contentAlignment = Alignment.CenterEnd) {
            label()?.let { text -> FastScrollerBubble(text) }
        }
    }

    FastScrollerThumb(
        isActive = isActive,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(thumbOffset)
            .then(modifier),
    )
}

@Composable
private fun FastScrollerThumb(isActive: Boolean, modifier: Modifier = Modifier) {
    val width by animateDpAsState(if (isActive) ThumbActiveWidth else ThumbWidth)
    val color by animateColorAsState(
        if (isActive) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline
    )

    Box(
        modifier = modifier.size(width = TouchZoneWidth, height = ThumbHeight),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(width = width, height = ThumbHeight).background(color, CircleShape))
    }
}

@Composable
private fun FastScrollerBubble(text: String) {
    Box(
        modifier = Modifier
            .clearAndSetSemantics {}
            .heightIn(min = BubbleMinHeight)
            .background(MaterialTheme.colorScheme.primaryContainer, BubbleShape)
            .padding(horizontal = KlickrTheme.spacing.l),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

private val ActiveDurationAfterScroll = 1.seconds

private val TrackMargin = 16.dp
/** Doesn't reach the touch target of the buttons at the end of the rows, 24dp away from the edge. */
private val TouchZoneWidth = 24.dp
private val ThumbHeight = 56.dp
private val ThumbWidth = 5.dp
private val ThumbActiveWidth = 8.dp
private val BubbleMinHeight = 40.dp
private val BubbleEndMargin = 32.dp
private val BubbleShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 4.dp, bottomStart = 20.dp)

@ComponentPreviews
@Composable
private fun FastScrollerPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Box(modifier = Modifier.size(width = 240.dp, height = 200.dp)) {
                FastScrollerContent(
                    isActive = false,
                    thumbOffset = { IntOffset.Zero },
                    label = { "Today" },
                )
                FastScrollerContent(
                    isActive = true,
                    thumbOffset = { IntOffset(x = 0, y = 72.dp.roundToPx()) },
                    label = { "Last week" },
                )
                FastScrollerContent(
                    isActive = true,
                    thumbOffset = { IntOffset(x = 0, y = 144.dp.roundToPx()) },
                    label = { null },
                )
            }
        }
    }
}
