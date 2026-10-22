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

import android.view.MotionEvent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.ScreenOverlay
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.rememberScreenCornerRadius
import com.buzbuz.smartautoclicker.core.ui.views.gesture.record.GestureRecorder
import com.buzbuz.smartautoclicker.core.ui.views.gesture.record.RecordedGesture
import com.buzbuz.smartautoclicker.core.common.overlays.R as OverlaysR
import com.buzbuz.smartautoclicker.core.ui.R as UiR

import kotlinx.coroutines.delay

import kotlin.time.Duration.Companion.seconds

/**
 * Records the gesture made by the user on the screen, as for [ScreenOverlay]: displayed fullscreen below the menu,
 * over the other screen overlays declared before it. The screen borders are highlighted while recording, and the
 * instructions are displayed until the user starts the gesture.
 *
 * Only usable in the content of a MenuDestination. A gesture recorded in an orientation is meaningless in the other:
 * the recording is cancelled when the screen is rotated.
 *
 * @param onGestureChanged the gesture being recorded, on each of its changes. Null once it is discarded. Its positions
 *                         are screen positions.
 * @param onGestureRecorded called once the user has released all fingers, with the recorded gesture. Null if nothing
 *                          was recorded.
 * @param onCancelled called when the screen is rotated during the recording.
 * @param maxDurationMs the recording ends automatically once the gesture lasts this duration.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GestureRecorderScreenOverlay(
    onGestureChanged: (gesture: RecordedGesture?) -> Unit,
    onGestureRecorded: (gesture: RecordedGesture?) -> Unit,
    onCancelled: () -> Unit,
    maxDurationMs: Long = Long.MAX_VALUE,
) {
    val currentOnGestureChanged by rememberUpdatedState(onGestureChanged)
    val currentOnGestureRecorded by rememberUpdatedState(onGestureRecorded)
    val currentOnCancelled by rememberUpdatedState(onCancelled)

    // The content of the ScreenOverlay is lost when the menu is hidden: the states are hoisted here
    var areInstructionsVisible by remember { mutableStateOf(true) }
    val density = LocalDensity.current.density
    val recorder = remember(density) {
        GestureRecorder(displayDensity = density) { gesture, isFinished ->
            if (gesture != null) areInstructionsVisible = false

            if (isFinished) currentOnGestureRecorded(gesture)
            else currentOnGestureChanged(gesture)
        }
    }
    SideEffect { recorder.maxDurationMs = maxDurationMs }

    DisposableEffect(recorder) {
        onDispose { recorder.clearCapture() }
    }

    LaunchedEffect(Unit) {
        delay(INSTRUCTIONS_AUTO_HIDE_DELAY)
        areInstructionsVisible = false
    }

    val orientation = LocalConfiguration.current.orientation
    val recordingOrientation = remember { orientation }
    LaunchedEffect(orientation) {
        if (orientation != recordingOrientation) currentOnCancelled()
    }

    ScreenOverlay {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInteropFilter { event ->
                    val isConsumed = recorder.processEvent(event)
                    if (event.actionMasked == MotionEvent.ACTION_CANCEL) currentOnGestureChanged(null)
                    isConsumed
                },
        ) {
            RecorderScreenBorder()

            AnimatedVisibility(
                visible = areInstructionsVisible,
                modifier = Modifier.align(Alignment.TopCenter),
                enter = slideInVertically { height -> -height },
                exit = slideOutVertically { height -> -height },
            ) {
                RecorderInstructions()
            }
        }
    }
}

@Composable
internal fun RecorderScreenBorder() {
    val color = KlickrTheme.overlay.gestureRecorder
    val thickness = KlickrTheme.overlay.gestureRecorderStroke.thickness
    val screenCornerRadius = rememberScreenCornerRadius()

    Canvas(modifier = Modifier.fillMaxSize()) {
        val thicknessPx = thickness.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(thicknessPx / 2, thicknessPx / 2),
            size = Size(size.width - thicknessPx, size.height - thicknessPx),
            cornerRadius = CornerRadius(screenCornerRadius),
            style = Stroke(thicknessPx),
        )
    }
}

@Composable
private fun RecorderInstructions() {
    val blinkingAlpha by rememberInfiniteTransition(label = "RecordingBlink").animateFloat(
        initialValue = 1f,
        targetValue = RECORDING_ICON_MIN_ALPHA,
        animationSpec = infiniteRepeatable(tween(RECORDING_ICON_BLINK_DURATION_MS), RepeatMode.Reverse),
        label = "RecordingBlinkAlpha",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Black, 0.7f to FadeColor, 1f to Color.Transparent))
            .padding(
                start = KlickrTheme.spacing.xl,
                end = KlickrTheme.spacing.xl,
                top = KlickrTheme.spacing.xxl,
                bottom = KlickrTheme.spacing.xxl * 2,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s, Alignment.CenterHorizontally),
    ) {
        Image(
            painter = painterResource(UiR.drawable.ic_recording),
            contentDescription = null,
            modifier = Modifier.alpha(blinkingAlpha),
        )
        Text(
            text = stringResource(OverlaysR.string.overlay_instructions_gesture_record),
            style = KlickrTheme.overlay.text,
        )
    }
}

private val FadeColor = Color(0x88000000)
private val INSTRUCTIONS_AUTO_HIDE_DELAY = 3.seconds
private const val RECORDING_ICON_BLINK_DURATION_MS = 500
private const val RECORDING_ICON_MIN_ALPHA = 0.5f
