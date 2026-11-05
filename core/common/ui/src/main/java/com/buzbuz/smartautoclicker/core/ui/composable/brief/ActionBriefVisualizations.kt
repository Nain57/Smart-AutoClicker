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
package com.buzbuz.smartautoclicker.core.ui.composable.brief

import android.graphics.PointF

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.ANIMATION_START_DELAY_MS
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.ActionCanvasStyle
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.ArcLabel
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.GestureLabelPadding
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.WaypointLabel
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.animateGestureProgress
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.drawConditionImage
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.drawGlow
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.drawTraveler
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.drawWaypoint
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.getTravelerPosition
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.rememberLabelTextPaint
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.toAnimationDuration
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.toOffset
import com.buzbuz.smartautoclicker.core.ui.model.GestureAnimationSegment
import com.buzbuz.smartautoclicker.core.ui.model.GestureDescription
import com.buzbuz.smartautoclicker.core.ui.model.GestureFingerPath
import com.buzbuz.smartautoclicker.core.ui.model.GestureWaypoint
import com.buzbuz.smartautoclicker.core.ui.model.GestureWaypointCondition

import kotlinx.coroutines.delay

import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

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

        delay(ANIMATION_START_DELAY_MS.milliseconds)
        while (true) {
            outerRadiusRatio.animateTo(CLICK_PRESSED_RADIUS_RATIO, tween(CLICK_PRESS_DURATION_MS, easing = FastOutSlowInEasing))
            delay(pressDurationMs.milliseconds)
            outerRadiusRatio.animateTo(1f, tween(CLICK_PRESS_DURATION_MS, easing = FastOutSlowInEasing))
            delay(CLICK_REPEAT_DELAY_MS.milliseconds)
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
        delay(ANIMATION_START_DELAY_MS.milliseconds)
        while (true) {
            handRotation.snapTo(0f)
            handRotation.animateTo(360f, tween(animationDurationMs, easing = LinearEasing))
            delay(PAUSE_REPEAT_DELAY_MS.milliseconds)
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
        progressRatio.animateGestureProgress(description.totalDurationMs, isAnimated)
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
                val color = if (isHeldWaypoint) heldColor else colors.finger
                drawWaypoint(
                    position = waypoint.position.toOffset(),
                    color = color,
                    glowColor = style.backgroundColor,
                    label = waypoint.condition?.label?.let { text ->
                        val textColor = colors.label.copy(alpha = colors.label.alpha * color.alpha)
                        WaypointLabel(text, textColor, labelTextPaint, labelPadding, labels)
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

private fun GestureDescription.toConditionImages(): List<Pair<Offset, ImageBitmap>> =
    fingers.flatMap { finger ->
        finger.waypoints.mapNotNull { waypoint ->
            waypoint.condition?.bitmap?.let { bitmap -> waypoint.position.toOffset() to bitmap.asImageBitmap() }
        }
    }

private val PauseHandHalfWidth = 2.dp
private val PauseHandBottomOffset = 2.dp
private val PauseHandCornerRadius = 2.dp

private const val CLICK_PRESSED_RADIUS_RATIO = 0.75f
private const val CLICK_PRESS_DURATION_MS = 250
private const val CLICK_REPEAT_DELAY_MS = 500L
private const val PAUSE_MIN_ANIMATION_DURATION_MS = 500L
private const val PAUSE_REPEAT_DELAY_MS = 500L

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
