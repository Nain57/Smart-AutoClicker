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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.modifier.forwardTouchesToWindowsBelow

/**
 * Dims the whole screen, except a hole over [target]. The gestures starting in [target] are forwarded to the overlay
 * window below, see [forwardTouchesToWindowsBelow], the other ones are blocked.
 *
 * Only usable in the content of a FullscreenDestination. Same drawing as the View based tutorial overlay: a circle hole
 * for a square-ish target, a rounded rectangle otherwise.
 *
 * @param target the element to show, in screen coordinates. Null to dim the whole screen.
 * @param onTargetGestureEnd called at the end of each gesture forwarded to [target], with true if it was completed,
 * false if it was cancelled.
 */
@Composable
fun Spotlight(
    target: Rect?,
    modifier: Modifier = Modifier,
    scrimColor: Color = KlickrTheme.overlay.scrim,
    onTargetGestureEnd: (isCompleted: Boolean) -> Unit = {},
) {
    val density = LocalDensity.current
    val borderWidthPx = with(density) { HOLE_BORDER_WIDTH.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawSpotlight(target, scrimColor, borderWidthPx) },
    ) {
        if (target == null || target.isEmpty) return@Box

        Box(
            modifier = Modifier
                .offset { target.topLeft.round() }
                .size(with(density) { DpSize(target.width.toDp(), target.height.toDp()) })
                .forwardTouchesToWindowsBelow(onTargetGestureEnd),
        )
    }
}

private fun DrawScope.drawSpotlight(target: Rect?, scrimColor: Color, borderWidthPx: Float) {
    if (target == null || target.isEmpty) {
        drawRect(scrimColor)
        return
    }

    val hole = target.toHolePath()
    clipPath(hole, ClipOp.Difference) {
        drawRect(scrimColor)
    }
    drawPath(hole, HOLE_BORDER_COLOR, style = Stroke(borderWidthPx))
}

private fun Rect.toHolePath(): Path = Path().apply {
    if (width in (height * 0.5f)..(height * 1.5f)) {
        addOval(Rect(center, radius = height * 0.8f))
    } else {
        addRoundRect(
            RoundRect(
                rect = Rect(
                    left = left - width * 0.025f,
                    top = top - height * 0.025f,
                    right = right + width * 0.025f,
                    bottom = bottom + height * 0.025f,
                ),
                cornerRadius = CornerRadius(HOLE_CORNER_RADIUS_PX),
            )
        )
    }
}

/** Same values as the View based tutorial overlay of feature:tutorial. */
private val HOLE_BORDER_COLOR = Color.White
private val HOLE_BORDER_WIDTH = 3.dp
private const val HOLE_CORNER_RADIUS_PX = 25f
