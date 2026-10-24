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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ImageCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.ScreenOverlay

import kotlin.math.roundToInt

/**
 * Displays a capture of the screen over it, below the menu, with a cross showing the selected pixel and a magnifier
 * showing the pixels around it. The pixel below a touch on the capture or on the magnifier is selected.
 *
 * Only usable in the content of a MenuDestination, as [ScreenOverlay].
 *
 * @param capture the capture of the screen, stretched over it.
 * @param selectedPixel the selected pixel, in capture pixels.
 * @param selectedColor the color of the [selectedPixel].
 * @param selectedColorText the [selectedColor] as displayed to the user.
 * @param onPixelSelected called with the pixel touched by the user, in capture pixels.
 * @param visible false to hide the capture and the magnifier, letting the touches reach the application below.
 */
@Composable
fun PixelSelectorScreenOverlay(
    capture: ImageBitmap,
    selectedPixel: IntOffset,
    selectedColor: Color,
    selectedColorText: String,
    onPixelSelected: (IntOffset) -> Unit,
    visible: Boolean = true,
) {
    val style = KlickrTheme.overlay
    val captureSize = IntSize(capture.width, capture.height)
    val currentOnPixelSelected by rememberUpdatedState(onPixelSelected)

    ScreenOverlay(visible = visible) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val bounds = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            val selectedPosition = pixelToScreenPosition(selectedPixel, bounds, captureSize)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(captureSize) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val canvasSize = size.toSize()
                            currentOnPixelSelected(screenPositionToPixel(down.position, canvasSize, captureSize))

                            drag(down.id) { change ->
                                change.consume()
                                currentOnPixelSelected(screenPositionToPixel(change.position, canvasSize, captureSize))
                            }
                        }
                    },
            ) {
                drawImage(image = capture, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))

                val thickness = style.pixelSelector.thickness.toPx()
                drawLine(
                    color = style.viewPrimary,
                    start = Offset(0f, selectedPosition.y),
                    end = Offset(size.width, selectedPosition.y),
                    strokeWidth = thickness,
                )
                drawLine(
                    color = style.viewPrimary,
                    start = Offset(selectedPosition.x, 0f),
                    end = Offset(selectedPosition.x, size.height),
                    strokeWidth = thickness,
                )
            }

            val magnifierMargin = style.pixelSelector.magnifierMargin
            val sideMargin = KlickrTheme.spacing.l
            val magnifierModifier = when (getMagnifierPlacement(selectedPosition, bounds)) {
                MagnifierPlacement.TOP -> Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = magnifierMargin, start = sideMargin, end = sideMargin)
                MagnifierPlacement.BOTTOM -> Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = magnifierMargin, start = sideMargin, end = sideMargin)
                MagnifierPlacement.START -> Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = sideMargin)
                MagnifierPlacement.END -> Modifier
                    .align(Alignment.CenterEnd)
                    .padding(horizontal = sideMargin)
            }

            PixelMagnifier(
                capture = capture,
                selectedPixel = selectedPixel,
                selectedColor = selectedColor,
                selectedColorText = selectedColorText,
                onPixelSelected = onPixelSelected,
                modifier = magnifierModifier,
            )
        }
    }
}

@Composable
private fun PixelMagnifier(
    capture: ImageBitmap,
    selectedPixel: IntOffset,
    selectedColor: Color,
    selectedColorText: String,
    onPixelSelected: (IntOffset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = KlickrTheme.overlay.pixelSelector
    val captureSize = IntSize(capture.width, capture.height)
    val currentSelectedPixel by rememberUpdatedState(selectedPixel)
    val currentOnPixelSelected by rememberUpdatedState(onPixelSelected)

    ElevatedCard(modifier = modifier) {
        Box(
            modifier = Modifier.padding(horizontal = KlickrTheme.spacing.s, vertical = KlickrTheme.spacing.l),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Canvas(
                modifier = Modifier
                    .size(style.magnifierSize)
                    .pointerInput(captureSize, style.magnifierPixelRatio) {
                        detectTapGestures { position ->
                            val area = getMagnifierArea(
                                size.toSize(), currentSelectedPixel, captureSize, style.magnifierPixelRatio,
                            )
                            currentOnPixelSelected(area.pixelAt(position, captureSize))
                        }
                    },
            ) {
                drawMagnifier(
                    capture = capture,
                    area = getMagnifierArea(size, selectedPixel, captureSize, style.magnifierPixelRatio),
                    selectedPixel = selectedPixel,
                )
            }

            OutlinedCard(modifier = Modifier.padding(bottom = KlickrTheme.spacing.s)) {
                Row(
                    modifier = Modifier.padding(horizontal = KlickrTheme.spacing.s, vertical = KlickrTheme.spacing.l),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(style.colorIndicatorSize)
                            .border(ColorIndicatorBorderWidth, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                            .padding(ColorIndicatorBorderWidth)
                            .background(selectedColor, CircleShape),
                    )
                    Text(
                        text = selectedColorText,
                        modifier = Modifier.padding(start = KlickrTheme.spacing.l),
                        style = KlickrTheme.typography.fieldTitle,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMagnifier(capture: ImageBitmap, area: MagnifierArea, selectedPixel: IntOffset) {
    val imageArea = area.imageArea

    clipRect {
        drawImage(
            image = capture,
            srcOffset = area.visiblePixels.topLeft,
            srcSize = area.visiblePixels.size,
            dstOffset = imageArea.topLeft,
            dstSize = imageArea.size,
            filterQuality = FilterQuality.None,
        )

        drawPixelGrid(area, Color.White, GRID_OUTLINE_WIDTH_PX)
        drawPixelGrid(area, Color.Black, GRID_WIDTH_PX)
    }

    val selectedArea = area.pixelArea(selectedPixel)
    drawPixelOutline(selectedArea.topLeft, selectedArea.size, Color.Black, SELECTOR_OUTLINE_WIDTH_PX)
    drawPixelOutline(selectedArea.topLeft, selectedArea.size, Color.White, SELECTOR_WIDTH_PX)
}

private fun DrawScope.drawPixelGrid(area: MagnifierArea, color: Color, width: Float) {
    val imageArea = area.imageArea

    for (column in 0..area.visiblePixels.width) {
        val x = (imageArea.left + column * area.pixelSize).toFloat()
        drawLine(color, Offset(x, imageArea.top.toFloat()), Offset(x, imageArea.bottom.toFloat()), width)
    }
    for (row in 0..area.visiblePixels.height) {
        val y = (imageArea.top + row * area.pixelSize).toFloat()
        drawLine(color, Offset(imageArea.left.toFloat(), y), Offset(imageArea.right.toFloat(), y), width)
    }
}

/** Draw a rectangle around a pixel, the stroke not covering it. */
private fun DrawScope.drawPixelOutline(topLeft: IntOffset, size: IntSize, color: Color, width: Float) {
    val offset = SELECTOR_OUTLINE_WIDTH_PX / 2
    drawRect(
        color = color,
        topLeft = Offset(topLeft.x - offset, topLeft.y - offset),
        size = Size(size.width + offset * 2, size.height + offset * 2),
        style = Stroke(width),
    )
}

private val ColorIndicatorBorderWidth = 2.dp
private const val GRID_OUTLINE_WIDTH_PX = 3f
private const val GRID_WIDTH_PX = 1f
private const val SELECTOR_OUTLINE_WIDTH_PX = 7f
private const val SELECTOR_WIDTH_PX = 5f

@ComponentPreviews
@Composable
private fun PixelMagnifierPreview() {
    val capture = remember {
        ImageBitmap(PREVIEW_CAPTURE_SIZE, PREVIEW_CAPTURE_SIZE).apply {
            val canvas = ImageCanvas(this)
            val paint = Paint()
            for (x in 0 until PREVIEW_CAPTURE_SIZE) for (y in 0 until PREVIEW_CAPTURE_SIZE) {
                paint.color = if ((x + y) % 2 == 0) Color.Red else Color.Blue
                canvas.drawRect(x.toFloat(), y.toFloat(), x + 1f, y + 1f, paint)
            }
        }
    }

    KlickrTheme(dynamicColor = false) {
        PixelMagnifier(
            capture = capture,
            selectedPixel = IntOffset(PREVIEW_CAPTURE_SIZE / 2, PREVIEW_CAPTURE_SIZE / 2),
            selectedColor = Color.Red,
            selectedColorText = "#FFFF0000",
            onPixelSelected = {},
        )
    }
}

private const val PREVIEW_CAPTURE_SIZE = 16
