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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.selector

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.ScreenOverlay

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Displays a capture of the screen over it, below the menu, with an area selector allowing the user to select a part
 * of it. The capture can be moved and zoomed with the touches outside of the selector.
 *
 * When displayed, the capture is zoomed out to show the user it is not the actual screen.
 *
 * Only usable in the content of a MenuDestination, as [ScreenOverlay].
 *
 * @param capture the capture of the screen, of the size given to the [state].
 * @param visible false to hide the capture and the selector, letting the touches reach the application below.
 */
@Composable
fun ImageSelectorScreenOverlay(
    state: ImageSelectorState,
    capture: ImageBitmap,
    visible: Boolean = true,
) {
    val imageStyle = KlickrTheme.overlay.imageSelector
    val selectorAnimation = rememberAreaSelectorAnimation(state.selector, imageStyle.area)

    // The capture can't be moved while it is animated, the gestures would fight the animation
    var isShowAnimationRunning by remember(state) { mutableStateOf(true) }
    LaunchedEffect(state) {
        animate(
            initialValue = state.zoomLevel,
            targetValue = imageStyle.zoomRange.start,
            animationSpec = tween(imageStyle.showCaptureAnimationDurationMs, easing = DecelerateEasing),
        ) { zoomLevel, _ -> state.zoomTo(zoomLevel) }
        isShowAnimationRunning = false
    }

    ScreenOverlay(visible = visible) {
        AreaSelectorCanvas(
            state = state.selector,
            animation = selectorAnimation,
            areaStyle = imageStyle.area,
            pinchHintMargin = imageStyle.pinchHintIconMargin,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size -> state.setBounds(Rect(Offset.Zero, size.toSize())) }
                .pointerInput(state) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        if (isShowAnimationRunning) return@detectTransformGestures

                        state.zoomTo(state.zoomLevel * zoom, centroid)
                        state.moveCaptureBy(pan)
                    }
                },
            drawBehindSelector = {
                val captureArea = state.captureArea
                drawRect(Color.Black)
                drawImage(
                    image = capture,
                    dstOffset = IntOffset(captureArea.left.roundToInt(), captureArea.top.roundToInt()),
                    dstSize = IntSize(captureArea.width.roundToInt(), captureArea.height.roundToInt()),
                )
            },
        )
    }
}

/** Equivalent of a DecelerateInterpolator with a factor of 2. */
private val DecelerateEasing = Easing { fraction -> 1f - (1f - fraction).pow(4) }
