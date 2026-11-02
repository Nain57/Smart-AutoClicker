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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.brief

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.colors.FingerColors
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureAnimationSegment
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureDescription
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureFingerPath
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureWaypoint
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureWaypointCondition

import kotlinx.coroutines.delay

import kotlin.math.PI
import kotlin.math.max

/*
 * The visualizations of the actions on the screen, for the visualization of an ItemBriefScreenOverlay. Positions are
 * screen positions, and the animations are looping while animate is true.
 */

/**
 * A click at [position].
 *
 * @param position where the click is made. Ignored when there is a [clickedContent].
 * @param clickedContent what is clicked on, displayed by the caller in the box. The click is made at its center.
 */
@Composable
fun ClickBriefVisualization(
    position: PointF?,
    pressDurationMs: Long,
    animate: Boolean,
    modifier: Modifier = Modifier,
    clickedContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    val style = rememberActionCanvasStyle()
    val outerRadiusRatio = remember { Animatable(1f) }
    LaunchedEffect(position, pressDurationMs, animate) {
        outerRadiusRatio.snapTo(1f)
        if (!animate) return@LaunchedEffect

        delay(ANIMATION_START_DELAY_MS)
        while (true) {
            outerRadiusRatio.animateTo(CLICK_PRESSED_RADIUS_RATIO, tween(CLICK_PRESS_DURATION_MS, easing = FastOutSlowInEasing))
            delay(pressDurationMs)
            outerRadiusRatio.animateTo(1f, tween(CLICK_PRESS_DURATION_MS, easing = FastOutSlowInEasing))
            delay(CLICK_REPEAT_DELAY_MS)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        clickedContent?.invoke(this)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val clickPosition = when {
                clickedContent != null -> center
                position != null -> position.toOffset()
                else -> return@Canvas
            }

            val outerRadius = style.radius.toPx() * outerRadiusRatio.value
            drawGlow(clickPosition, outerRadius, style.backgroundColor)
            drawCircle(style.primaryColor, outerRadius, clickPosition, style = Stroke(style.thickness.toPx()))
            drawCircle(style.primaryColor, style.innerRadius.toPx(), clickPosition)
        }
    }
}

/** A pause, as a clock at the center of the screen. */
@Composable
fun PauseBriefVisualization(
    durationMs: Long,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val style = rememberActionCanvasStyle()
    val handRotation = remember { Animatable(0f) }
    LaunchedEffect(durationMs, animate) {
        handRotation.snapTo(0f)
        if (!animate) return@LaunchedEffect

        val animationDurationMs = max(durationMs, PAUSE_MIN_ANIMATION_DURATION_MS).toAnimationDuration()
        delay(ANIMATION_START_DELAY_MS)
        while (true) {
            handRotation.snapTo(0f)
            handRotation.animateTo(360f, tween(animationDurationMs, easing = LinearEasing))
            delay(PAUSE_REPEAT_DELAY_MS)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val radius = style.radius.toPx()
        val thickness = style.thickness.toPx()
        val handHalfWidth = PauseHandHalfWidth.toPx()

        drawGlow(center, radius, style.backgroundColor)
        drawCircle(style.primaryColor, radius, center, style = Stroke(thickness))
        rotate(handRotation.value, pivot = center) {
            drawRoundRect(
                color = style.primaryColor,
                topLeft = Offset(center.x - handHalfWidth, center.y - (radius - thickness * 1.5f)),
                size = Size(handHalfWidth * 2, radius - thickness * 1.5f + PauseHandBottomOffset.toPx()),
                cornerRadius = CornerRadius(PauseHandCornerRadius.toPx()),
            )
        }
    }
}

/** For the actions without any visual effect on the screen: their [icon] at the center of the screen. */
@Composable
fun IconBriefVisualization(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
) {
    val style = rememberActionCanvasStyle()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGlow(center, style.radius.toPx(), style.backgroundColor)
        }
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(style.radius * 2),
            colorFilter = ColorFilter.tint(style.primaryColor),
        )
    }
}

/** The path of each finger of a gesture, with a traveler moving along them when animated. */
@Composable
fun GestureBriefVisualization(
    description: GestureDescription,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val style = rememberActionCanvasStyle()
    val isAnimated = animate && description.totalDurationMs > 0L &&
            description.fingers.any { it.animationSegments.isNotEmpty() }

    val progressRatio = remember { Animatable(0f) }
    LaunchedEffect(description, isAnimated) {
        progressRatio.snapTo(0f)
        if (!isAnimated) return@LaunchedEffect

        val durationMs = max(description.totalDurationMs, GESTURE_MIN_ANIMATION_DURATION_MS).toAnimationDuration()
        delay(ANIMATION_START_DELAY_MS)
        while (true) {
            progressRatio.snapTo(0f)
            progressRatio.animateTo(1f, tween(durationMs, easing = LinearEasing))
            delay(GESTURE_REPEAT_DELAY_MS)
        }
    }

    val fingerColors = KlickrTheme.colors.gestureFingers
    val heldColor = KlickrTheme.colors.gestureFingerHeld
    val labelTextPaint = rememberLabelTextPaint()
    val labelPadding = with(LocalDensity.current) { GestureLabelPadding.toPx() }
    val conditionImages = remember(description) { description.toConditionImages() }
    val labels = remember(description) { mutableMapOf<String, ArcLabel>() }

    Canvas(modifier = modifier.fillMaxSize()) {
        conditionImages.forEach { (position, image) -> drawConditionImage(position, image) }

        description.fingers.forEachIndexed { fingerIndex, finger ->
            val waypoints = finger.waypoints
            if (waypoints.isEmpty()) return@forEachIndexed

            val colors = fingerColors[fingerIndex % fingerColors.size]
            for (i in 1 until waypoints.size) {
                drawLine(
                    color = style.primaryColor,
                    start = waypoints[i - 1].position.toOffset(),
                    end = waypoints[i].position.toOffset(),
                    strokeWidth = style.innerRadius.toPx() / 2,
                )
            }

            waypoints.forEachIndexed { waypointIndex, waypoint ->
                val isHeldWaypoint = finger.isHeld && waypointIndex == waypoints.lastIndex
                drawWaypoint(
                    waypoint = waypoint,
                    color = if (isHeldWaypoint) heldColor else colors.finger,
                    labelColors = colors,
                    label = waypoint.condition?.label?.let { text ->
                        WaypointLabel(text, labelTextPaint, labelPadding, labels)
                    },
                    style = style,
                )
            }

            if (isAnimated) {
                val fingerTimeMs = (progressRatio.value * description.totalDurationMs - finger.startTimeMs)
                    .coerceIn(0f, finger.durationMs.toFloat())
                finger.getTravelerPosition(fingerTimeMs)?.let { position -> drawTraveler(position, style) }
            }
        }
    }
}

private class ActionCanvasStyle(
    val primaryColor: Color,
    val backgroundColor: Color,
    val radius: Dp,
    val innerRadius: Dp,
    val thickness: Dp,
)

@Composable
private fun rememberActionCanvasStyle(): ActionCanvasStyle {
    val primaryColor = KlickrTheme.overlay.viewPrimary
    val backgroundColor = KlickrTheme.overlay.briefBackground
    val positionSelector = KlickrTheme.overlay.positionSelector

    return remember(primaryColor, backgroundColor, positionSelector) {
        ActionCanvasStyle(
            primaryColor = primaryColor,
            backgroundColor = backgroundColor,
            radius = positionSelector.radius,
            innerRadius = positionSelector.innerRadius,
            thickness = positionSelector.thickness,
        )
    }
}

@Composable
private fun rememberLabelTextPaint(): TextPaint {
    val textSizePx = with(LocalDensity.current) { GestureLabelTextSize.toPx() }
    return remember(textSizePx) {
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = textSizePx }
    }
}

private class WaypointLabel(
    val text: String,
    val textPaint: TextPaint,
    val paddingPx: Float,
    /** Labels already laid out along the waypoint circle, by text. */
    val layouts: MutableMap<String, ArcLabel>,
)

private class ArcLabel(val text: String, val sweepDegrees: Float)

private fun DrawScope.drawWaypoint(
    waypoint: GestureWaypoint,
    color: Color,
    labelColors: FingerColors,
    label: WaypointLabel?,
    style: ActionCanvasStyle,
) {
    val position = waypoint.position.toOffset()
    val radius = style.radius.toPx()
    val thickness = style.thickness.toPx()

    drawGlow(position, radius, style.backgroundColor)
    if (label != null) drawLabelledOuterCircle(position, color, labelColors.label, label, radius, thickness)
    else drawCircle(color, radius, position, style = Stroke(thickness))
    drawCircle(color, style.innerRadius.toPx(), position)
}

private fun DrawScope.drawLabelledOuterCircle(
    position: Offset,
    color: Color,
    textColor: Color,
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

    textPaint.color = textColor.copy(alpha = textColor.alpha * color.alpha).toArgb()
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

private fun DrawScope.drawTraveler(position: Offset, style: ActionCanvasStyle) {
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

private fun GestureDescription.toConditionImages(): List<Pair<Offset, ImageBitmap>> =
    fingers.flatMap { finger ->
        finger.waypoints.mapNotNull { waypoint ->
            waypoint.condition?.bitmap?.let { bitmap -> waypoint.position.toOffset() to bitmap.asImageBitmap() }
        }
    }

private fun PointF.toOffset(): Offset = Offset(x, y)

private fun Long.toAnimationDuration(): Int = coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

private val PauseHandHalfWidth = 2.dp
private val PauseHandBottomOffset = 2.dp
private val PauseHandCornerRadius = 2.dp
private val GestureLabelTextSize = 10.sp
private val GestureLabelPadding = 2.dp

private const val GLOW_GRADIENT_RADIUS_RATIO = 1.75f
private const val ANIMATION_START_DELAY_MS = 250L
private const val CLICK_PRESSED_RADIUS_RATIO = 0.75f
private const val CLICK_PRESS_DURATION_MS = 250
private const val CLICK_REPEAT_DELAY_MS = 500L
private const val PAUSE_MIN_ANIMATION_DURATION_MS = 500L
private const val PAUSE_REPEAT_DELAY_MS = 500L
private const val GESTURE_MIN_ANIMATION_DURATION_MS = 250L
private const val GESTURE_REPEAT_DELAY_MS = 1_000L

@ScreenPreviews
@Composable
private fun GestureBriefVisualizationPreview() {
    KlickrTheme(dynamicColor = false) {
        GestureBriefVisualization(
            description = GestureDescription(
                fingers = listOf(
                    GestureFingerPath(
                        waypoints = listOf(
                            GestureWaypoint(PointF(200f, 400f)),
                            GestureWaypoint(
                                position = PointF(700f, 900f),
                                condition = GestureWaypointCondition(label = "Victory"),
                            ),
                        ),
                        durationMs = 500,
                        animationSegments = listOf(GestureAnimationSegment.Move(0, 1, 500)),
                    ),
                    GestureFingerPath(
                        waypoints = listOf(GestureWaypoint(PointF(300f, 1400f))),
                        isHeld = true,
                    ),
                ),
                totalDurationMs = 500,
            ),
            animate = false,
            modifier = Modifier.background(Color.DarkGray),
        )
    }
}
