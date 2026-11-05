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

import android.graphics.PointF

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureAnimationSegment
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureFingerPath
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureWaypoint
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureWaypointCondition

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
        progressRatio.animateGestureProgress(totalDurationMs, isAnimated)
    }

    val style = ActionCanvasStyle(
        primaryColor = KlickrTheme.overlay.viewPrimary,
        backgroundColor = KlickrTheme.overlay.briefBackground,
        radius = KlickrTheme.overlay.positionSelector.radius,
        innerRadius = KlickrTheme.overlay.positionSelector.innerRadius,
        thickness = KlickrTheme.overlay.positionSelector.thickness,
    )
    val fingerColors = KlickrTheme.colors.gestureFingers
    val heldColor = KlickrTheme.colors.gestureFingerHeld
    val labelTextPaint = rememberLabelTextPaint()
    val labelPadding = with(LocalDensity.current) { GestureLabelPadding.toPx() }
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

private fun List<IndexedValue<GestureFingerPath>>.toConditionImages(): List<Pair<Offset, ImageBitmap>> =
    flatMap { (_, finger) ->
        finger.waypoints.mapNotNull { waypoint ->
            waypoint.condition?.bitmap?.let { bitmap -> waypoint.position.toOffset() to bitmap.asImageBitmap() }
        }
    }

/** Dimmer glow for the waypoints that can't be edited. */
private val FixedGlowColor = Color(0x42000000)
private val LineThickness = 3.dp

private const val FIXED_WAYPOINT_ALPHA = 110 / 255f
private const val LINE_ALPHA = 200 / 255f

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
