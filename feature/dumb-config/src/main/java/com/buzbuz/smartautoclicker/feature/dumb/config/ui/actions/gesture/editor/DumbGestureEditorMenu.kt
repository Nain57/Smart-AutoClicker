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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.gesture.editor

import android.graphics.Point

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButtonColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuSurface
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.gesture.GestureEditorScreenOverlay
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.gesture.GestureEditorTarget
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureDescription
import com.buzbuz.smartautoclicker.feature.dumb.config.R

/**
 * Displays a dumb gesture on the screen, and lets the user reposition its motions by dragging their waypoints.
 *
 * The overlay windows are not restored after a process death, holding the callbacks of the [mode] in the destination
 * is safe.
 *
 * @param gesture the gesture to edit. It is only given back through the callbacks of the [mode].
 */
internal class DumbGestureEditorDestination(
    val gesture: DumbAction.DumbGesture,
    val mode: DumbGestureEditorMode,
) : MenuDestination

/** What the user edits in a [DumbGestureEditorDestination]. */
internal sealed interface DumbGestureEditorMode {

    /**
     * All waypoints of the finger at [fingerIndex] can be moved, and the finger can be replaced by recording a new one.
     *
     * @param onGestureEdited called with the edited gesture once the edition is confirmed.
     */
    class AllMotions(
        val fingerIndex: Int,
        val onGestureEdited: (DumbAction.DumbGesture) -> Unit,
    ) : DumbGestureEditorMode

    /**
     * Only the waypoint of the motion [motionId] can be moved, to any touch on the screen.
     *
     * @param onPositionConfirmed called with the position of the waypoint once the edition is confirmed, even if it
     *                            wasn't moved.
     */
    class SingleMotion(
        val motionId: Identifier,
        val onPositionConfirmed: (Point) -> Unit,
    ) : DumbGestureEditorMode
}

@Composable
internal fun DumbGestureEditorScreen(
    backStack: OverlayBackStack,
    destination: DumbGestureEditorDestination,
    viewModel: DumbGestureEditorViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    DumbGestureEditorMenu(
        uiState = uiState,
        onConfirmClicked = dropUnlessResumed {
            when (val mode = destination.mode) {
                is DumbGestureEditorMode.AllMotions -> mode.onGestureEdited(viewModel.getEditedGesture())
                is DumbGestureEditorMode.SingleMotion -> viewModel.getTargetPosition()?.let(mode.onPositionConfirmed)
            }
            close()
        },
        onCancelClicked = dropUnlessResumed {
            if (uiState.isRecording) viewModel.cancelRecording()
            else close()
        },
        onRecordClicked = dropUnlessResumed(block = viewModel::startRecording),
        onToggleGestureVisibilityClicked = viewModel::toggleGestureVisibility,
    )

    GestureEditorScreenOverlay(
        gesture = uiState.gesture,
        target = uiState.target,
        onPositionDragEnded = { fingerIndex, motionId, position ->
            viewModel.updateMotionPosition(fingerIndex, motionId, position.x, position.y)
        },
        visible = uiState.isGestureVisible,
        isRecording = uiState.isRecording,
        onFingerRecorded = viewModel::setRecordedFinger,
        onRecordingCancelled = viewModel::cancelRecording,
    )
}

/** While recording, only cancelling the recording is possible. */
@Composable
internal fun DumbGestureEditorMenu(
    uiState: DumbGestureEditorUiState,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    onRecordClicked: () -> Unit,
    onToggleGestureVisibilityClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayMenuSurface(modifier = modifier) {
        OverlayMenuButtonColumn {
            OverlayMenuButton(
                icon = R.drawable.ic_confirm,
                contentDescription = stringResource(R.string.content_desc_confirm),
                onClick = onConfirmClicked,
                enabled = !uiState.isRecording,
            )
            OverlayMenuButton(
                icon = R.drawable.ic_cancel,
                contentDescription = stringResource(R.string.content_desc_go_back),
                onClick = onCancelClicked,
            )
            if (uiState.isRecordAvailable) {
                OverlayMenuButton(
                    icon = R.drawable.ic_gesture_record,
                    contentDescription = stringResource(R.string.content_desc_record_gesture),
                    onClick = onRecordClicked,
                    enabled = uiState.isGestureVisible && !uiState.isRecording,
                )
            }
            OverlayMenuButton(
                icon = if (uiState.isGestureVisible) R.drawable.ic_visible_on else R.drawable.ic_visible_off,
                contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                onClick = onToggleGestureVisibilityClicked,
                enabled = !uiState.isRecording,
            )
            OverlayMenuMoveButton(
                icon = R.drawable.ic_move,
                contentDescription = stringResource(R.string.content_desc_move_menu),
                enabled = !uiState.isRecording,
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun DumbGestureEditorMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            DumbGestureEditorMenu(
                uiState = DumbGestureEditorUiState(
                    gesture = GestureDescription(fingers = emptyList(), totalDurationMs = 0L),
                    target = GestureEditorTarget.AllMotions(fingerIndex = 0),
                    isRecordAvailable = true,
                ),
                onConfirmClicked = {},
                onCancelClicked = {},
                onRecordClicked = {},
                onToggleGestureVisibilityClicked = {},
            )
        }
    }
}
