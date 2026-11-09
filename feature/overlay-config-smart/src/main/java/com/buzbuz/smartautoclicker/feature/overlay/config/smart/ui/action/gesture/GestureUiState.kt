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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position.GesturePositionUiState

/** State of the [GestureDialog]. */
data class GestureUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    val finger: GestureFingerUiState,
    /** The motions of the selected finger, from its press to its release. */
    val motions: List<GestureMotionUiState>,
    /** False before Android O, as holding a finger still requires stroke continuation. */
    val isAddWaitVisible: Boolean,
)

/** The finger selected in the [GestureDialog], among all fingers of the gesture. */
data class GestureFingerUiState(
    val count: Int,
    val selectedIndex: Int,
    val indexesInError: Set<Int>,
    /** The delay before the press of the finger, in milliseconds. */
    val startTimeMs: String,
    /** False for the first finger, always starting the gesture. */
    val isStartTimeEditable: Boolean,
    /** False for the first finger, the only one able to hold, and as a gesture always keeps a finger. */
    val isDeletable: Boolean,
    /** The time at which the finger is released, over the maximum duration of a gesture. */
    val durationDescription: String,
    val durationError: Boolean,
)

/** A motion of the selected finger. Its fields are displayed only while it is expanded. */
sealed interface GestureMotionUiState {
    val id: Identifier
    val isExpanded: Boolean
    /** Summary of the motion, displayed while it is collapsed. */
    val description: String
    val isInError: Boolean

    /** A motion between the press and the release, that can be moved among the others or deleted. */
    sealed interface Intermediate : GestureMotionUiState {
        val canMoveUp: Boolean
        val canMoveDown: Boolean
    }

    data class Press(
        override val id: Identifier,
        override val isExpanded: Boolean,
        override val description: String,
        override val isInError: Boolean,
        val position: GesturePositionUiState,
        /** False when the parent event has no screen condition to press on, forcing a press on a position. */
        val isConditionSelectionVisible: Boolean,
        val offsetDescription: String,
    ) : GestureMotionUiState

    data class Move(
        override val id: Identifier,
        override val isExpanded: Boolean,
        override val description: String,
        override val isInError: Boolean,
        override val canMoveUp: Boolean,
        override val canMoveDown: Boolean,
        val position: GesturePositionUiState,
        val isConditionSelectionVisible: Boolean,
        val offsetDescription: String,
        val durationMs: String,
        val durationError: Boolean,
    ) : Intermediate

    data class Wait(
        override val id: Identifier,
        override val isExpanded: Boolean,
        override val description: String,
        override val isInError: Boolean,
        override val canMoveUp: Boolean,
        override val canMoveDown: Boolean,
        val durationMs: String,
        val durationError: Boolean,
    ) : Intermediate

    data class Release(
        override val id: Identifier,
        override val isExpanded: Boolean,
        override val description: String,
        override val isInError: Boolean,
        /** False when the finger can't hold, as there is nothing to configure then. */
        val isExpandable: Boolean,
        val releaseWhen: ReleaseWhenItem,
        val releaseWhenDescription: String,
        /** The hold duration in milliseconds, null if the finger isn't released after a duration. */
        val holdDurationMs: String?,
        val holdDurationError: Boolean,
    ) : GestureMotionUiState
}

sealed class ReleaseWhenItem(@StringRes title: Int) : DropdownItem(title) {
    data object Now : ReleaseWhenItem(R.string.field_gesture_release_when_item_now)
    data object UntilActionsEnd : ReleaseWhenItem(R.string.field_gesture_release_when_item_until_actions_end)
    data object OnceUnfulfilled : ReleaseWhenItem(R.string.field_gesture_release_when_item_once_unfulfilled)
    data object ForDuration : ReleaseWhenItem(R.string.field_gesture_release_when_item_for_duration)
}

internal val releaseWhenItems: List<ReleaseWhenItem> =
    listOf(
        ReleaseWhenItem.Now,
        ReleaseWhenItem.UntilActionsEnd,
        ReleaseWhenItem.OnceUnfulfilled,
        ReleaseWhenItem.ForDuration,
    )
