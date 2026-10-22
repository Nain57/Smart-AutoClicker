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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.gesture.editor

import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.gesture.GestureEditorTarget
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureDescription

/**
 * @param gesture the edited gesture, with its positions resolved on the screen. Null while it is loading.
 * @param target the part of the [gesture] the user can edit.
 * @param isRecordAvailable true if the displayed finger can be replaced by recording a new one.
 * @param isRecording true while the user is recording a new finger on the screen.
 * @param isGestureVisible false when the gesture is hidden to let the touches reach the application below.
 */
data class GestureEditorUiState(
    val gesture: GestureDescription?,
    val target: GestureEditorTarget,
    val isRecordAvailable: Boolean,
    val isRecording: Boolean = false,
    val isGestureVisible: Boolean = true,
)
