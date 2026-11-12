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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.brief

import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.Rect

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect as GeometryRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.ui.composable.rememberScreenCornerRadius

import kotlin.math.max
import kotlin.math.min

/**
 * Shows where a screen condition is looking on the screen. Must fill the screen, as the positions of the
 * [visualization] are screen positions.
 *
 * @param bitmapProvider loads the bitmap of an image condition, null if it can't be loaded.
 */
@Composable
internal fun ScreenConditionBriefCanvas(
    visualization: ScreenConditionBriefVisualization,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    val style = BriefCanvasStyle(
        selectorColor = KlickrTheme.overlay.viewPrimary,
        backgroundColor = KlickrTheme.overlay.briefBackground,
        thickness = KlickrTheme.overlay.positionSelector.thickness,
        cornerRadius = KlickrTheme.overlay.positionSelector.cornerRadius,
    )

    when (visualization) {
        is ScreenConditionBriefVisualization.Color -> Canvas(modifier.fillMaxSize()) {
            drawColorCondition(visualization.position, style)
        }

        is ScreenConditionBriefVisualization.Image -> {
            val bitmap by produceState<ImageBitmap?>(null, visualization.condition.path) {
                value = bitmapProvider(visualization.condition)?.asImageBitmap()
            }
            val screenCornerRadius = rememberScreenCornerRadius()

            Canvas(modifier.fillMaxSize()) {
                drawImageCondition(visualization, bitmap, screenCornerRadius, style)
            }
        }

        is ScreenConditionBriefVisualization.Text -> {
            val textMeasurer = rememberTextMeasurer()
            Canvas(modifier.fillMaxSize()) {
                drawTextCondition(visualization, textMeasurer, style)
            }
        }

        is ScreenConditionBriefVisualization.Trigger -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(visualization.icon),
                contentDescription = null,
                modifier = Modifier.size(TriggerIconSize),
                tint = style.selectorColor,
            )
        }
    }
}

private class BriefCanvasStyle(
    val selectorColor: Color,
    val backgroundColor: Color,
    val thickness: Dp,
    val cornerRadius: Dp,
)

private fun DrawScope.drawColorCondition(position: Point, style: BriefCanvasStyle) {
    val strokeWidth = ColorCrossThickness.toPx()
    drawLine(style.selectorColor, Offset(0f, position.y.toFloat()), Offset(size.width, position.y.toFloat()), strokeWidth)
    drawLine(style.selectorColor, Offset(position.x.toFloat(), 0f), Offset(position.x.toFloat(), size.height), strokeWidth)
}

private fun DrawScope.drawImageCondition(
    visualization: ScreenConditionBriefVisualization.Image,
    bitmap: ImageBitmap?,
    screenCornerRadius: Float,
    style: BriefCanvasStyle,
) {
    bitmap?.let { image ->
        drawImage(
            image = image,
            dstOffset = IntOffset(visualization.imageArea.left, visualization.imageArea.top),
            dstSize = IntSize(visualization.imageArea.width(), visualization.imageArea.height()),
        )
    }

    val detectionArea = visualization.detectionArea
    if (detectionArea != null) {
        drawDetectionArea(detectionArea, style)
        return
    }

    // Detected on the whole screen: highlight the screen borders
    val thickness = style.thickness.toPx()
    drawRoundRect(
        color = style.selectorColor,
        topLeft = Offset(thickness / 2, thickness / 2),
        size = Size(size.width - thickness, size.height - thickness),
        cornerRadius = CornerRadius(screenCornerRadius),
        style = Stroke(thickness),
    )
}

private fun DrawScope.drawTextCondition(
    visualization: ScreenConditionBriefVisualization.Text,
    textMeasurer: TextMeasurer,
    style: BriefCanvasStyle,
) {
    val (borderTopLeft, borderSize) = drawDetectionArea(visualization.detectionArea, style) { topLeft, areaSize ->
        if (visualization.text.isEmpty()) return@drawDetectionArea
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.5f to TextGradientCenterColor,
                1f to Color.Transparent,
                startY = topLeft.y,
                endY = topLeft.y + areaSize.height,
            ),
            topLeft = topLeft,
            size = areaSize,
            cornerRadius = CornerRadius(style.cornerRadius.toPx()),
        )
    }
    if (visualization.text.isEmpty()) return

    val margin = TextMargin.toPx() + style.thickness.toPx() / 2
    val maxWidth = borderSize.width - 2 * margin
    val maxHeight = borderSize.height - 2 * margin
    if (maxWidth <= 0 || maxHeight <= 0) return

    val maxTextSize = MaxTextSize.toSp()
    val textStyle = TextStyle(color = style.selectorColor, fontSize = maxTextSize)
    val maxSizeLayout = textMeasurer.measure(visualization.text, textStyle, softWrap = false, maxLines = 1)
    val scale = min(1f, min(maxWidth / maxSizeLayout.size.width, maxHeight / maxSizeLayout.size.height))
    val layout =
        if (scale >= 1f) maxSizeLayout
        else textMeasurer.measure(
            text = visualization.text,
            style = textStyle.copy(fontSize = maxTextSize * scale),
            softWrap = false,
            maxLines = 1,
        )

    drawText(
        textLayoutResult = layout,
        topLeft = Offset(
            x = borderTopLeft.x + (borderSize.width - layout.size.width) / 2,
            y = borderTopLeft.y + (borderSize.height - layout.size.height) / 2,
        ),
    )
}

/**
 * Darken the screen around the [area], and draw its border.
 *
 * @param drawInBorder drawn in the border, below it.
 * @return the top left position and size of the border.
 */
private fun DrawScope.drawDetectionArea(
    area: Rect,
    style: BriefCanvasStyle,
    drawInBorder: DrawScope.(topLeft: Offset, size: Size) -> Unit = { _, _ -> },
): Pair<Offset, Size> {
    val background = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(GeometryRect(Offset.Zero, size))
        addRect(
            GeometryRect(
                area.left.toFloat(), area.top.toFloat(), area.right.toFloat(), area.bottom.toFloat(),
            )
        )
    }
    drawPath(background, style.backgroundColor)

    val thickness = style.thickness.toPx()
    val borderTopLeft = Offset(max(0f, area.left - thickness), max(0f, area.top - thickness))
    val borderSize = Size(
        width = min(size.width, area.right + thickness) - borderTopLeft.x,
        height = min(size.height, area.bottom + thickness) - borderTopLeft.y,
    )

    drawInBorder(borderTopLeft, borderSize)
    drawRoundRect(
        color = style.selectorColor,
        topLeft = borderTopLeft,
        size = borderSize,
        cornerRadius = CornerRadius(style.cornerRadius.toPx()),
        style = Stroke(thickness),
    )

    return borderTopLeft to borderSize
}

private val ColorCrossThickness = 2.dp
private val TextMargin = 8.dp
private val MaxTextSize = 48.dp
private val TextGradientCenterColor = Color(0xA0000000)
private val TriggerIconSize = 128.dp

@ScreenPreviews
@Composable
private fun ScreenConditionBriefCanvasPreview() {
    KlickrTheme(dynamicColor = false) {
        ScreenConditionBriefCanvas(
            visualization = ScreenConditionBriefVisualization.Text(
                text = "Victory",
                detectionArea = Rect(200, 600, 800, 900),
            ),
            bitmapProvider = { null },
            modifier = Modifier.background(Color.DarkGray),
        )
    }
}
