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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.gesture

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureAnimationSegment
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureFingerPath
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureWaypoint
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureWaypointCondition

import kotlinx.coroutines.delay

import kotlin.math.PI
import kotlin.math.max

/**
 * Draws the fingers of a gesture being edited. Must fill the screen, as the waypoint positions are screen positions.
 * The waypoints that can't be edited are dimmed.
 *
 * @param fingers the fingers to draw, with their index in the gesture to keep their color.
 * @param totalDurationMs the duration of the whole gesture, the timeline of the fingers animation.
 * @param animate true to animate the fingers as they are executed, false to display them still.
 */
@Composable
internal fun GestureEditorCanvas(
    fingers: List<IndexedValue<GestureFingerPath>>,
    totalDurationMs: Long,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val isAnimated = animate && totalDurationMs > 0L && fingers.any { it.value.animationSegments.isNotEmpty() }

    val progressRatio = remember { Animatable(0f) }
    LaunchedEffect(fingers, totalDurationMs, isAnimated) {
        progressRatio.snapTo(0f)
        if (!isAnimated) return@LaunchedEffect

        val durationMs = max(totalDurationMs, MIN_ANIMATION_DURATION_MS).toAnimationDuration()
        delay(ANIMATION_START_DELAY_MS)
        while (true) {
            progressRatio.snapTo(0f)
            progressRatio.animateTo(1f, tween(durationMs, easing = LinearEasing))
            delay(ANIMATION_REPEAT_DELAY_MS)
        }
    }

    val style = EditorCanvasStyle(
        primaryColor = KlickrTheme.overlay.viewPrimary,
        backgroundColor = KlickrTheme.overlay.briefBackground,
        radius = KlickrTheme.overlay.positionSelector.radius,
        innerRadius = KlickrTheme.overlay.positionSelector.innerRadius,
        thickness = KlickrTheme.overlay.positionSelector.thickness,
    )
    val fingerColors = KlickrTheme.colors.gestureFingers
    val heldColor = KlickrTheme.colors.gestureFingerHeld
    val labelTextPaint = rememberLabelTextPaint()
    val labelPadding = with(LocalDensity.current) { LabelPadding.toPx() }
    val conditionImages = remember(fingers) { fingers.toConditionImages() }
    val labels = remember { mutableMapOf<String, ArcLabel>() }

    Canvas(modifier = modifier.fillMaxSize()) {
        conditionImages.forEach { (position, image) -> drawConditionImage(position, image) }

        fingers.forEach { (fingerIndex, finger) ->
            val waypoints = finger.waypoints
            if (waypoints.isEmpty()) return@forEach

            val colors = fingerColors[fingerIndex % fingerColors.size]
            for (i in 1 until waypoints.size) {
                drawLine(
                    color = style.primaryColor.copy(alpha = LINE_ALPHA),
                    start = waypoints[i - 1].position.toOffset(),
                    end = waypoints[i].position.toOffset(),
                    strokeWidth = LineThickness.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            waypoints.forEachIndexed { waypointIndex, waypoint ->
                val isHeldWaypoint = finger.isHeld && waypointIndex == waypoints.lastIndex
                val alpha = if (waypoint.isEditable) 1f else FIXED_WAYPOINT_ALPHA
                drawWaypoint(
                    position = waypoint.position.toOffset(),
                    color = (if (isHeldWaypoint) heldColor else colors.finger).copy(alpha = alpha),
                    glowColor = if (waypoint.isEditable) style.backgroundColor else FixedGlowColor,
                    label = waypoint.condition?.label?.let { text ->
                        WaypointLabel(text, colors.label.copy(alpha = alpha), labelTextPaint, labelPadding, labels)
                    },
                    style = style,
                )
            }

            if (isAnimated) {
                val fingerTimeMs = (progressRatio.value * totalDurationMs - finger.startTimeMs)
                    .coerceIn(0f, finger.durationMs.toFloat())
                finger.getTravelerPosition(fingerTimeMs)?.let { position -> drawTraveler(position, style) }
            }
        }
    }
}

private class EditorCanvasStyle(
    val primaryColor: Color,
    val backgroundColor: Color,
    val radius: Dp,
    val innerRadius: Dp,
    val thickness: Dp,
)

@Composable
private fun rememberLabelTextPaint(): TextPaint {
    val textSizePx = with(LocalDensity.current) { LabelTextSize.toPx() }
    return remember(textSizePx) {
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = textSizePx }
    }
}

private class WaypointLabel(
    val text: String,
    val textColor: Color,
    val textPaint: TextPaint,
    val paddingPx: Float,
    /** Labels already laid out along the waypoint circle, by text. */
    val layouts: MutableMap<String, ArcLabel>,
)

private class ArcLabel(val text: String, val sweepDegrees: Float)

private fun DrawScope.drawWaypoint(
    position: Offset,
    color: Color,
    glowColor: Color,
    label: WaypointLabel?,
    style: EditorCanvasStyle,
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

private fun DrawScope.drawTraveler(position: Offset, style: EditorCanvasStyle) {
    val radius = style.innerRadius.toPx() * 2
    drawCircle(style.primaryColor, radius, position)
    drawCircle(style.backgroundColor, radius, position, style = Stroke(style.innerRadius.toPx() * 0.75f))
}

private fun DrawScope.drawConditionImage(position: Offset, image: ImageBitmap) {
    drawImage(
        image = image,
        topLeft = Offset(position.x - image.width / 2f, position.y - image.height / 2f),
    )
}

/** A circle filled with a gradient of [color], fading out around a waypoint of [radius]. */
private fun DrawScope.drawGlow(position: Offset, radius: Float, color: Color) {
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
private fun GestureFingerPath.getTravelerPosition(fingerTimeMs: Float): Offset? {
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

private fun List<IndexedValue<GestureFingerPath>>.toConditionImages(): List<Pair<Offset, ImageBitmap>> =
    flatMap { (_, finger) ->
        finger.waypoints.mapNotNull { waypoint ->
            waypoint.condition?.bitmap?.let { bitmap -> waypoint.position.toOffset() to bitmap.asImageBitmap() }
        }
    }

internal fun PointF.toOffset(): Offset = Offset(x, y)

/** Animation durations are Int, and a negative one is invalid. */
private fun Long.toAnimationDuration(): Int = coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

/** Dimmer glow for the waypoints that can't be edited. */
private val FixedGlowColor = Color(0x42000000)
private val LineThickness = 3.dp
private val LabelTextSize = 10.sp
private val LabelPadding = 2.dp

private const val FIXED_WAYPOINT_ALPHA = 110 / 255f
private const val LINE_ALPHA = 200 / 255f
private const val GLOW_GRADIENT_RADIUS_RATIO = 1.75f
private const val ANIMATION_START_DELAY_MS = 250L
private const val ANIMATION_REPEAT_DELAY_MS = 1_000L
private const val MIN_ANIMATION_DURATION_MS = 250L

@ScreenPreviews
@Composable
private fun GestureEditorCanvasPreview() {
    KlickrTheme(dynamicColor = false) {
        GestureEditorCanvas(
            fingers = listOf(
                IndexedValue(
                    index = 0,
                    value = GestureFingerPath(
                        waypoints = listOf(
                            GestureWaypoint(PointF(200f, 400f)),
                            GestureWaypoint(
                                position = PointF(700f, 900f),
                                isEditable = false,
                                condition = GestureWaypointCondition(label = "Victory"),
                            ),
                        ),
                        durationMs = 500,
                        animationSegments = listOf(GestureAnimationSegment.Move(0, 1, 500)),
                    ),
                ),
                IndexedValue(
                    index = 1,
                    value = GestureFingerPath(
                        waypoints = listOf(GestureWaypoint(PointF(300f, 1400f))),
                        isHeld = true,
                    ),
                ),
            ),
            totalDurationMs = 500,
            animate = false,
            modifier = Modifier.background(Color.DarkGray),
        )
    }
}
