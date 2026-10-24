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

import android.graphics.PointF
import android.view.MotionEvent

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.ScreenOverlay
import com.buzbuz.smartautoclicker.core.ui.views.gesture.record.GestureRecorder
import com.buzbuz.smartautoclicker.core.ui.views.gesture.record.RecordedGestureFinger
import com.buzbuz.smartautoclicker.core.ui.views.gesture.record.toFingerPath
import com.buzbuz.smartautoclicker.core.ui.views.gesture.record.toRecordedFingers
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureDescription
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureFingerPath

/** The part of a gesture edited on a [GestureEditorScreenOverlay]. */
sealed interface GestureEditorTarget {

    /**
     * Only the finger at [fingerIndex] is displayed. Its editable waypoints are moved by dragging them, and it can be
     * replaced by recording a new one.
     */
    data class AllMotions(val fingerIndex: Int) : GestureEditorTarget

    /**
     * Only the finger of the motion [motionId] is displayed, and only the waypoint of this motion can be moved: it
     * jumps to any touch on the screen.
     */
    data class SingleMotion(val motionId: Identifier) : GestureEditorTarget
}

/**
 * Displays a gesture on the screen, as for [ScreenOverlay]: fullscreen below the menu, over the other screen overlays
 * declared before it. The user edits the [target] of the gesture by dragging its waypoints, or by recording a new
 * finger while [isRecording]. The screen borders are highlighted while recording.
 *
 * Only usable in the content of a MenuDestination. A finger recorded in an orientation is meaningless in the other:
 * the recording is cancelled when the screen is rotated.
 *
 * @param gesture the gesture to edit. Its positions are screen positions.
 * @param onPositionDragEnded called once the user releases a dragged waypoint, with its new screen position. The
 *                            waypoint stays at this position until the next [gesture] is displayed.
 * @param visible false to hide the gesture, letting the touches reach the application below. Stop the recording
 *                before hiding it.
 * @param isRecording true to replace the displayed finger with the one recorded on the screen, only supported for a
 *                    [GestureEditorTarget.AllMotions].
 * @param onFingerRecorded called once the user has released all fingers, with the first recorded one. Null if nothing
 *                         was recorded.
 * @param onRecordingCancelled called when the screen is rotated during the recording.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GestureEditorScreenOverlay(
    gesture: GestureDescription?,
    target: GestureEditorTarget,
    onPositionDragEnded: (fingerIndex: Int, motionId: Identifier, position: IntOffset) -> Unit,
    visible: Boolean = true,
    isRecording: Boolean = false,
    onFingerRecorded: (finger: RecordedGestureFinger?) -> Unit = {},
    onRecordingCancelled: () -> Unit = {},
) {
    val displayedFingerIndex = gesture?.displayedFingerIndex(target)
    val recordingStartTimeMs = displayedFingerIndex?.let { gesture.fingers.getOrNull(it)?.startTimeMs } ?: 0L

    val currentGesture by rememberUpdatedState(gesture)
    val currentTarget by rememberUpdatedState(target)
    val currentRecordingStartTimeMs by rememberUpdatedState(recordingStartTimeMs)
    val currentOnPositionDragEnded by rememberUpdatedState(onPositionDragEnded)
    val currentOnFingerRecorded by rememberUpdatedState(onFingerRecorded)
    val currentOnRecordingCancelled by rememberUpdatedState(onRecordingCancelled)

    // The content of the ScreenOverlay is lost when the menu is hidden: the states are hoisted here
    var waypointDrag by remember { mutableStateOf<WaypointDrag?>(null) }
    var recordedPath by remember { mutableStateOf<GestureFingerPath?>(null) }

    val density = LocalDensity.current.density
    val recorder = remember(density) {
        GestureRecorder(displayDensity = density) { recorded, isFinished ->
            val firstFinger = recorded?.toRecordedFingers()?.firstOrNull()
            recordedPath = firstFinger?.toFingerPath(startTimeMs = currentRecordingStartTimeMs, isEditable = false)
            if (isFinished) currentOnFingerRecorded(firstFinger)
        }
    }
    // The recorded finger is placed at its start time, it must still end before the Android limit
    val defaultMaxDurationMs = remember(recorder) { recorder.maxDurationMs }
    SideEffect { recorder.maxDurationMs = (defaultMaxDurationMs - recordingStartTimeMs).coerceAtLeast(1L) }

    DisposableEffect(recorder) {
        onDispose { recorder.clearCapture() }
    }

    LaunchedEffect(isRecording) {
        recorder.clearCapture()
        recordedPath = null
        waypointDrag = null
    }

    // Keep the released waypoint at its dragged position until the edited gesture is received
    LaunchedEffect(gesture) {
        if (waypointDrag?.isActive != true) waypointDrag = null
    }

    val orientation = LocalConfiguration.current.orientation
    val recordingOrientation = remember(isRecording) { orientation }
    LaunchedEffect(orientation, isRecording) {
        if (isRecording && orientation != recordingOrientation) currentOnRecordingCancelled()
    }

    val renderedFingers = gesture?.renderedFingers(
        displayedFingerIndex = displayedFingerIndex,
        waypointDrag = waypointDrag,
        recordedPath = if (isRecording) recordedPath ?: EmptyFingerPath else null,
    ) ?: emptyList()

    ScreenOverlay(visible = visible) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isRecording) Modifier.pointerInteropFilter { event ->
                        val isConsumed = recorder.processEvent(event)
                        if (event.actionMasked == MotionEvent.ACTION_CANCEL) recordedPath = null
                        isConsumed
                    }
                    else Modifier.pointerInput(Unit) {
                        val touchRadiusPx = WaypointTouchRadius.toPx()

                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val grabbed = currentGesture?.grabWaypoint(currentTarget, down.position, touchRadiusPx)
                                ?: return@awaitEachGesture

                            down.consume()
                            waypointDrag = grabbed
                            val isCompleted = drag(down.id) { change ->
                                change.consume()
                                waypointDrag = waypointDrag?.copy(position = change.position)
                            }

                            val released = waypointDrag ?: return@awaitEachGesture
                            if (!isCompleted) {
                                waypointDrag = null
                                return@awaitEachGesture
                            }

                            waypointDrag = released.copy(isActive = false)
                            currentOnPositionDragEnded(released.fingerIndex, released.motionId, released.position.round())
                        }
                    },
                ),
        ) {
            GestureEditorCanvas(
                fingers = renderedFingers,
                totalDurationMs = gesture?.totalDurationMs ?: 0L,
                animate = !isRecording && waypointDrag?.isActive != true,
            )

            if (isRecording) RecorderScreenBorder()
        }
    }
}

/** The waypoint dragged by the user, kept once released until the edited gesture is received. */
private data class WaypointDrag(
    val fingerIndex: Int,
    val motionId: Identifier,
    val position: Offset,
    val isActive: Boolean = true,
)

/** @return the index of the finger displayed for the [target], null to display them all. */
private fun GestureDescription.displayedFingerIndex(target: GestureEditorTarget): Int? =
    when (target) {
        is GestureEditorTarget.AllMotions -> target.fingerIndex
        is GestureEditorTarget.SingleMotion ->
            fingers.indexOfFirst { finger -> finger.findEditableWaypoint(target.motionId) != null }
                .takeIf { it >= 0 }
    }

/** @param recordedPath the path replacing the displayed finger, null to display it as is. */
private fun GestureDescription.renderedFingers(
    displayedFingerIndex: Int?,
    waypointDrag: WaypointDrag?,
    recordedPath: GestureFingerPath?,
): List<IndexedValue<GestureFingerPath>> {
    val fingers = fingers.mapIndexed { index, finger -> IndexedValue(index, finger.withDraggedWaypoint(waypointDrag)) }

    return when {
        displayedFingerIndex == null -> fingers
        recordedPath != null -> listOf(IndexedValue(displayedFingerIndex, recordedPath))
        else -> listOfNotNull(fingers.getOrNull(displayedFingerIndex))
    }
}

/**
 * @return the waypoint grabbed by a touch at [position]: in single motion, the target one moved to the touch, and the
 * nearest editable one within [touchRadiusPx] otherwise. Null if there is none.
 */
private fun GestureDescription.grabWaypoint(
    target: GestureEditorTarget,
    position: Offset,
    touchRadiusPx: Float,
): WaypointDrag? =
    when (target) {
        is GestureEditorTarget.SingleMotion -> {
            val fingerIndex = displayedFingerIndex(target)
            fingerIndex?.let { WaypointDrag(fingerIndex, target.motionId, position) }
        }

        is GestureEditorTarget.AllMotions -> fingers.getOrNull(target.fingerIndex)?.waypoints
            ?.filter { waypoint -> waypoint.isEditable && waypoint.motionId != null }
            ?.map { waypoint -> waypoint to (waypoint.position.toOffset() - position).getDistance() }
            ?.filter { (_, distance) -> distance < touchRadiusPx }
            ?.minByOrNull { (_, distance) -> distance }
            ?.let { (waypoint, _) ->
                WaypointDrag(target.fingerIndex, checkNotNull(waypoint.motionId), waypoint.position.toOffset())
            }
    }

private fun GestureFingerPath.findEditableWaypoint(motionId: Identifier) =
    waypoints.find { waypoint -> waypoint.isEditable && waypoint.motionId == motionId }

private fun GestureFingerPath.withDraggedWaypoint(waypointDrag: WaypointDrag?): GestureFingerPath {
    waypointDrag ?: return this

    return copy(
        waypoints = waypoints.map { waypoint ->
            if (waypoint.isEditable && waypoint.motionId == waypointDrag.motionId) waypoint.copy(
                position = waypointDrag.position.toPointF(),
                condition = null,
            )
            else waypoint
        },
    )
}

private fun Offset.toPointF(): PointF = PointF(x, y)

private val EmptyFingerPath = GestureFingerPath(waypoints = emptyList())
private val WaypointTouchRadius = 36.dp
