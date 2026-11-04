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

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Draws a scrollbar over the end edge of the element while its content overflows. It stays visible at rest, showing
 * that the content can be scrolled before the user tries to.
 *
 * Must be placed before the `verticalScroll` modifier using the same [scrollState], to be drawn in the viewport.
 *
 * @param scrollState the state of the scrolled content.
 * @param color the color of the scrollbar.
 * @param verticalInset the space kept free above and below the scrollbar, to stay clear of rounded corners.
 * @param endMargin the space between the scrollbar and the end edge of the element. A negative value draws it outside
 * of the element, in the padding of its parent.
 */
fun Modifier.verticalScrollbar(
    scrollState: ScrollState,
    color: Color,
    verticalInset: Dp = 0.dp,
    endMargin: Dp = SCROLLBAR_DEFAULT_END_MARGIN,
): Modifier = drawWithContent {
    drawContent()

    val maxScroll = scrollState.maxValue
    if (maxScroll == 0) return@drawWithContent

    val inset = verticalInset.toPx()
    val trackHeight = size.height - inset * 2
    val thumbHeight = (trackHeight * size.height / (size.height + maxScroll))
        .coerceAtLeast(SCROLLBAR_MIN_HEIGHT.toPx())
        .coerceAtMost(trackHeight)
    val thumbTop = inset + (trackHeight - thumbHeight) * scrollState.value / maxScroll

    val thumbWidth = SCROLLBAR_WIDTH.toPx()
    val endMarginPx = endMargin.toPx()
    val thumbStart =
        if (layoutDirection == LayoutDirection.Rtl) endMarginPx else size.width - thumbWidth - endMarginPx

    drawRoundRect(
        color = color,
        topLeft = Offset(thumbStart, thumbTop),
        size = Size(thumbWidth, thumbHeight),
        cornerRadius = CornerRadius(thumbWidth / 2),
    )
}

private val SCROLLBAR_WIDTH: Dp = 4.dp
private val SCROLLBAR_DEFAULT_END_MARGIN: Dp = 4.dp
private val SCROLLBAR_MIN_HEIGHT: Dp = 24.dp

@ComponentPreviews
@Composable
private fun VerticalScrollbarPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .size(width = 240.dp, height = 120.dp)
                    .verticalScrollbar(scrollState, MaterialTheme.colorScheme.outline)
                    .verticalScroll(scrollState),
            ) {
                repeat(20) { index -> Text(text = "Line $index") }
            }
        }
    }
}
