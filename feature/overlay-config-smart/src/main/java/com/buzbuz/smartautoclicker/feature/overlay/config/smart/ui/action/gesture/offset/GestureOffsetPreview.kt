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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.offset

import android.graphics.Bitmap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The [reference] of the offset with the offset applied to its center drawn over it. The user touches or drags on it
 * to pick the offset, in px from the center, within its bounds. It fills the size given by its [modifier], the
 * reference is drawn at its size on the screen, scaled down with the offset if it doesn't fit.
 *
 * @param offset the offset to draw, null to draw nothing, when it can't be known before the detection.
 * @param bitmapProvider loads the bitmap of an image condition reference, null if it can't be loaded.
 * @param onOffsetChanged called with the offset touched by the user.
 */
@Composable
internal fun GestureOffsetVisualisation(
    offset: IntOffset?,
    reference: GestureOffsetReference,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onOffsetChanged: (IntOffset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val currentOnOffsetChanged by rememberUpdatedState(onOffsetChanged)

    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    val scale = reference.scaleToFit(viewSize)
    val currentScale by rememberUpdatedState(scale)

    val style = OffsetVisualisationStyle(
        primaryColor = KlickrTheme.overlay.viewPrimary,
        backgroundColor = KlickrTheme.overlay.briefBackground,
        thickness = KlickrTheme.overlay.positionSelector.thickness,
        cornerRadius = KlickrTheme.overlay.positionSelector.cornerRadius,
    )
    val selectorStyle = KlickrTheme.overlay.positionSelector

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { viewSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    var change = awaitFirstDown()
                    // The text fields don't display the updates of their value while focused
                    focusManager.clearFocus()

                    while (change.pressed) {
                        currentOnOffsetChanged(change.position.toOffsetFromCenter(size, currentScale))
                        change.consume()
                        change = awaitPointerEvent().changes.firstOrNull { it.id == change.id } ?: break
                    }
                }
            },
    ) {
        GestureOffsetReferenceContent(
            reference = reference,
            scale = scale,
            style = style,
            bitmapProvider = bitmapProvider,
            modifier = Modifier.align(Alignment.Center),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            offset ?: return@Canvas

            val position = center + Offset(offset.x * scale, offset.y * scale)
            val radius = selectorStyle.radius.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(style.backgroundColor, style.backgroundColor.copy(alpha = 0f)),
                    center = position,
                    radius = radius * 2f,
                ),
                radius = radius * 2f,
                center = position,
            )
            drawCircle(style.primaryColor, radius, position, style = Stroke(selectorStyle.thickness.toPx()))
            drawCircle(style.primaryColor, selectorStyle.innerRadius.toPx(), position)
        }
    }
}

/** Draws the [reference] centered in its parent, the [modifier] must center it. */
@Composable
private fun GestureOffsetReferenceContent(
    reference: GestureOffsetReference,
    scale: Float,
    style: OffsetVisualisationStyle,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    when (reference) {
        // The drawable tint attribute isn't resolved with the overlay theme, the tint must be set here
        GestureOffsetReference.Unknown -> Image(
            painter = painterResource(R.drawable.ic_image_condition_big),
            contentDescription = null,
            modifier = modifier,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
        )

        is GestureOffsetReference.Color -> Image(
            painter = painterResource(R.drawable.ic_image_condition_big),
            contentDescription = null,
            modifier = modifier,
            colorFilter = ColorFilter.tint(Color(reference.color)),
        )

        is GestureOffsetReference.Image -> {
            val bitmap by produceState<ImageBitmap?>(null, reference.condition.path) {
                value = bitmapProvider(reference.condition)?.asImageBitmap()
            }
            Canvas(modifier.fillMaxSize()) {
                drawImageReference(reference, bitmap, scale, style)
            }
        }

        is GestureOffsetReference.Text -> {
            val textMeasurer = rememberTextMeasurer()
            Canvas(modifier.fillMaxSize()) {
                drawTextReference(reference, textMeasurer, style)
            }
        }
    }
}

private class OffsetVisualisationStyle(
    val primaryColor: Color,
    val backgroundColor: Color,
    val thickness: Dp,
    val cornerRadius: Dp,
)

private fun DrawScope.drawImageReference(
    reference: GestureOffsetReference.Image,
    bitmap: ImageBitmap?,
    scale: Float,
    style: OffsetVisualisationStyle,
) {
    val imageSize = Size(reference.size.width * scale, reference.size.height * scale)
    val topLeft = center - Offset(imageSize.width / 2, imageSize.height / 2)

    bitmap?.let { image ->
        drawImage(
            image = image,
            dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
            dstSize = IntSize(imageSize.width.roundToInt(), imageSize.height.roundToInt()),
        )
    }
    drawReferenceBorder(topLeft, imageSize, style, cornerRadius = 0f)
}

private fun DrawScope.drawTextReference(
    reference: GestureOffsetReference.Text,
    textMeasurer: TextMeasurer,
    style: OffsetVisualisationStyle,
) {
    if (reference.text.isEmpty()) return

    val margin = TextMargin.toPx()
    val maxWidth = min(size.width, reference.maxSize.width.toFloat()) - 2 * margin
    val maxHeight = min(size.height, reference.maxSize.height.toFloat()) - 2 * margin
    if (maxWidth <= 0 || maxHeight <= 0) return

    val maxTextSize = MaxTextSize.toSp()
    val textStyle = TextStyle(color = style.primaryColor, fontSize = maxTextSize)
    val maxSizeLayout = textMeasurer.measure(reference.text, textStyle, softWrap = false, maxLines = 1)
    val textScale = min(1f, min(maxWidth / maxSizeLayout.size.width, maxHeight / maxSizeLayout.size.height))
    val layout =
        if (textScale >= 1f) maxSizeLayout
        else textMeasurer.measure(
            text = reference.text,
            style = textStyle.copy(fontSize = maxTextSize * textScale),
            softWrap = false,
            maxLines = 1,
        )

    val boxSize = Size(layout.size.width + 2 * margin, layout.size.height + 2 * margin)
    val topLeft = center - Offset(boxSize.width / 2, boxSize.height / 2)
    val cornerRadius = style.cornerRadius.toPx()

    drawRoundRect(
        color = style.backgroundColor,
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = CornerRadius(cornerRadius),
    )
    drawText(
        textLayoutResult = layout,
        topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f),
    )
    drawReferenceBorder(topLeft, boxSize, style, cornerRadius)
}

private fun DrawScope.drawReferenceBorder(
    topLeft: Offset,
    size: Size,
    style: OffsetVisualisationStyle,
    cornerRadius: Float,
) {
    val thickness = style.thickness.toPx()
    drawRoundRect(
        color = style.primaryColor,
        topLeft = topLeft - Offset(thickness / 2, thickness / 2),
        size = Size(size.width + thickness, size.height + thickness),
        cornerRadius = CornerRadius(cornerRadius),
        style = Stroke(thickness),
    )
}

/**
 * @return the scale to apply to the reference and the offset for the reference to fit in [viewSize], with room around
 * it to pick an offset outside of it. Never above 1: the reference is drawn at its size on the screen.
 */
private fun GestureOffsetReference.scaleToFit(viewSize: IntSize): Float {
    val referenceSize = when (this) {
        is GestureOffsetReference.Image -> size
        GestureOffsetReference.Unknown, is GestureOffsetReference.Color, is GestureOffsetReference.Text -> return 1f
    }
    if (referenceSize.width <= 0 || referenceSize.height <= 0 || viewSize.width <= 0 || viewSize.height <= 0) return 1f

    return min(
        1f,
        min(
            viewSize.width * MaxReferenceRatio / referenceSize.width,
            viewSize.height * MaxReferenceRatio / referenceSize.height,
        ),
    )
}

/**
 * The pointer keeps being tracked when dragged out of the visualisation, the offset stays on its border. The offset is
 * in px on the screen, the visualisation is drawn at [scale].
 */
private fun Offset.toOffsetFromCenter(size: IntSize, scale: Float): IntOffset =
    IntOffset(
        x = ((x.coerceIn(0f, size.width.toFloat()) - size.width / 2f) / scale).roundToInt(),
        y = ((y.coerceIn(0f, size.height.toFloat()) - size.height / 2f) / scale).roundToInt(),
    )

/** The part of the visualisation the reference can take, the rest is left to pick an offset around it. */
private const val MaxReferenceRatio = 0.6f
private val TextMargin = 8.dp
private val MaxTextSize = 32.dp

private val GestureOffsetPreviewHeight = 400.dp

@ComponentPreviews
@Composable
private fun GestureOffsetVisualisationPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            GestureOffsetVisualisation(
                offset = IntOffset(40, -25),
                reference = GestureOffsetReference.Color(color = 0xFFE53935.toInt()),
                bitmapProvider = { null },
                onOffsetChanged = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(GestureOffsetPreviewHeight),
            )
        }
    }
}
