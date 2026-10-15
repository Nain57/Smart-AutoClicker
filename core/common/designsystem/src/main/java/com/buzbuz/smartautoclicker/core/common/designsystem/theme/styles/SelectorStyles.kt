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
package com.buzbuz.smartautoclicker.core.common.designsystem.theme.styles

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/*
 * Geometry and timings of the views drawn on a Canvas over the user's screen.
 * Their colors are the ones of the OverlayStyle, so they are not repeated here.
 */

/**
 * Circular target showing a position on the screen, for the item briefs and the click offset.
 * Drawn with [OverlayStyle.viewPrimary] over [OverlayStyle.briefBackground].
 */
@Immutable
data class PositionSelectorStyle(
    val radius: Dp = 28.dp,
    val innerRadius: Dp = 3.dp,
    val thickness: Dp = 6.dp,
    val cornerRadius: Dp = 2.dp,
)

/** Stroke of a recorded gesture, drawn with [OverlayStyle.gestureRecorder]. */
@Immutable
data class GestureRecorderStyle(
    val thickness: Dp = 10.dp,
    val length: Dp = 60.dp,
)

/**
 * Pixel picker, drawn with [OverlayStyle.viewPrimary] over [OverlayStyle.selectorBackground], with a magnifier showing
 * the pixels around the selected one.
 *
 * @param magnifierPixelRatio the part of the magnifier width taken by one pixel of the capture.
 * @param magnifierMargin the distance between the magnifier and the border of the screen.
 */
@Immutable
data class PixelSelectorStyle(
    val thickness: Dp = 1.dp,
    val magnifierSize: Dp = 250.dp,
    val magnifierPixelRatio: Float = 0.1f,
    val magnifierMargin: Dp = 48.dp,
    val colorIndicatorSize: Dp = 24.dp,
)

/**
 * Resizable rectangle selecting an area of the screen, with hints showing how to move and resize it.
 * Drawn with [OverlayStyle.viewPrimary] over [OverlayStyle.selectorBackground].
 */
@Immutable
data class AreaSelectorStyle(
    val thickness: Dp = 4.dp,
    val cornerRadius: Dp = 2.dp,
    val defaultSize: DpSize = DpSize(230.dp, 130.dp),
    val resizeHandleSize: Dp = 50.dp,
    val hintIconSize: Dp = 30.dp,
    val hintIconMargin: Dp = 5.dp,
    val hintFadeDurationMs: Int = 500,
    val hintsAllFadeDelayMs: Int = 500,
    val showAnimationDurationMs: Int = 500,
)

/** [AreaSelectorStyle] used on a zoomable screen capture, to select the image of a condition. */
@Immutable
data class ImageSelectorStyle(
    val area: AreaSelectorStyle = AreaSelectorStyle(),
    val pinchHintIconMargin: Dp = 100.dp,
    val showCaptureAnimationDurationMs: Int = 750,
    val zoomRange: ClosedFloatingPointRange<Float> = 0.8f..15f,
)
