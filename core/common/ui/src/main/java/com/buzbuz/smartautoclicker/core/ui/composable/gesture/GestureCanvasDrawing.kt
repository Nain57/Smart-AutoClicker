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
package com.buzbuz.smartautoclicker.core.ui.composable.gesture

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.buzbuz.smartautoclicker.core.ui.model.GestureAnimationSegment
import com.buzbuz.smartautoclicker.core.ui.model.GestureFingerPath

import kotlinx.coroutines.delay

import kotlin.math.PI
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

internal class ActionCanvasStyle(
    val primaryColor: Color,
    val backgroundColor: Color,
    val radius: Dp,
    val innerRadius: Dp,
    val thickness: Dp,
)

internal class WaypointLabel(
    val text: String,
    /** Used as is: any alpha coming from the waypoint must already be applied. */
    val textColor: Color,
    val textPaint: TextPaint,
    val paddingPx: Float,
    /** Labels already laid out along the waypoint circle, by text. */
    val layouts: MutableMap<String, ArcLabel>,
)

internal class ArcLabel(val text: String, val sweepDegrees: Float)

@Composable
internal fun rememberLabelTextPaint(): TextPaint {
    val textSizePx = with(LocalDensity.current) { GestureLabelTextSize.toPx() }
    return remember(textSizePx) {
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = textSizePx }
    }
}

/**
 * Resets this progress ratio then, if [isAnimated], loops it from 0 to 1 along a gesture of [totalDurationMs] until
 * cancelled. To be called from a LaunchedEffect, which decides what restarts the animation.
 */
internal suspend fun Animatable<Float, AnimationVector1D>.animateGestureProgress(
    totalDurationMs: Long,
    isAnimated: Boolean,
) {
    snapTo(0f)
    if (!isAnimated) return

    val durationMs = max(totalDurationMs, GESTURE_MIN_ANIMATION_DURATION_MS).toAnimationDuration()
    delay(ANIMATION_START_DELAY_MS.milliseconds)
    while (true) {
        snapTo(0f)
        animateTo(1f, tween(durationMs, easing = LinearEasing))
        delay(GESTURE_REPEAT_DELAY_MS.milliseconds)
    }
}

internal fun DrawScope.drawWaypoint(
    position: Offset,
    color: Color,
    glowColor: Color,
    label: WaypointLabel?,
    style: ActionCanvasStyle,
) {
    val radius = style.radius.toPx()
    val thickness = style.thickness.toPx()

    drawGlow(position, radius, glowColor)
    if (label != null) drawLabelledOuterCircle(position, color, label, radius, thickness)
    else drawCircle(color, radius, position, style = Stroke(thickness))
    drawCircle(color, style.innerRadius.toPx(), position)
}

/**
 * Draws the outer circle thickened inward to contain the [label], curved along it and centered at its bottom. The
 * label can go all around the circle and is ellipsized when it doesn't fit.
 */
private fun DrawScope.drawLabelledOuterCircle(
    position: Offset,
    color: Color,
    label: WaypointLabel,
    radius: Float,
    thickness: Float,
) {
    val textPaint = label.textPaint
    val bandWidth = textPaint.descent() - textPaint.ascent() + label.paddingPx * 2
    val arcRadius = radius + thickness / 2f - bandWidth / 2f
    if (arcRadius <= 0f) {
        drawCircle(color, radius, position, style = Stroke(thickness))
        return
    }

    drawCircle(color, arcRadius, position, style = Stroke(bandWidth))

    val layout = label.layouts.getOrPut(label.text) {
        // Keep a gap between the label end and start when it goes all around the circle
        val maxWidth = (2 * PI * arcRadius).toFloat() - bandWidth
        val text = TextUtils.ellipsize(label.text, textPaint, maxWidth, TextUtils.TruncateAt.END).toString()
        ArcLabel(text, Math.toDegrees((textPaint.measureText(text) / arcRadius).toDouble()).toFloat())
    }

    // Clockwise angles from the right; going counterclockwise along the bottom keeps the text upright.
    val arcPath = Path().apply {
        arcTo(
            RectF(position.x - arcRadius, position.y - arcRadius, position.x + arcRadius, position.y + arcRadius),
            90f + layout.sweepDegrees / 2f,
            -layout.sweepDegrees,
            true,
        )
    }

    textPaint.color = label.textColor.toArgb()
    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.drawTextOnPath(
            layout.text,
            arcPath,
            0f,
            -(textPaint.descent() + textPaint.ascent()) / 2f,
            textPaint,
        )
    }
}

internal fun DrawScope.drawTraveler(position: Offset, style: ActionCanvasStyle) {
    val radius = style.innerRadius.toPx() * 2
    drawCircle(style.primaryColor, radius, position)
    drawCircle(style.backgroundColor, radius, position, style = Stroke(style.innerRadius.toPx() * 0.75f))
}

internal fun DrawScope.drawConditionImage(position: Offset, image: ImageBitmap) {
    drawImage(
        image = image,
        topLeft = Offset(position.x - image.width / 2f, position.y - image.height / 2f),
    )
}

/** A circle filled with a gradient of [color], fading out around a waypoint of [radius]. */
internal fun DrawScope.drawGlow(position: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = 0f)),
            center = position,
            radius = radius * GLOW_GRADIENT_RADIUS_RATIO,
        ),
        radius = radius * 2f,
        center = position,
    )
}

/** @return the position of the finger at [fingerTimeMs] in its own timeline, null if it has no animation. */
internal fun GestureFingerPath.getTravelerPosition(fingerTimeMs: Float): Offset? {
    if (animationSegments.isEmpty()) return null

    var elapsedMs = 0f
    for (segment in animationSegments) {
        if (fingerTimeMs <= elapsedMs + segment.durationMs) {
            return when (segment) {
                is GestureAnimationSegment.Move -> {
                    val from = waypoints.getOrNull(segment.fromWpIdx)?.position ?: return null
                    val to = waypoints.getOrNull(segment.toWpIdx)?.position ?: return null
                    val ratio = if (segment.durationMs > 0L) (fingerTimeMs - elapsedMs) / segment.durationMs else 1f
                    Offset(from.x + (to.x - from.x) * ratio, from.y + (to.y - from.y) * ratio)
                }

                is GestureAnimationSegment.Wait -> waypoints.getOrNull(segment.wpIdx)?.position?.toOffset()
            }
        }

        elapsedMs += segment.durationMs
    }

    return waypoints.lastOrNull()?.position?.toOffset()
}

internal fun PointF.toOffset(): Offset = Offset(x, y)

/** Animation durations are Int, and a negative one is invalid. */
internal fun Long.toAnimationDuration(): Int = coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

internal val GestureLabelPadding = 2.dp
private val GestureLabelTextSize = 10.sp

internal const val ANIMATION_START_DELAY_MS = 250L
private const val GLOW_GRADIENT_RADIUS_RATIO = 1.75f
private const val GESTURE_MIN_ANIMATION_DURATION_MS = 250L
private const val GESTURE_REPEAT_DELAY_MS = 1_000L
