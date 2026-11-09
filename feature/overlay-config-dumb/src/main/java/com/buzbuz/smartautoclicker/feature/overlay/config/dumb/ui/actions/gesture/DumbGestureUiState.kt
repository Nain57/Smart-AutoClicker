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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.gesture

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.InfiniteValueUiState

/** State of the [DumbGestureDialog]. */
internal data class DumbGestureUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    val repeatCount: InfiniteValueUiState,
    /** The delay between two repetitions, in milliseconds. */
    val repeatDelay: String,
    val repeatDelayError: Boolean,
    val finger: DumbGestureFingerUiState,
    /** The motions of the selected finger, from its press to its release. */
    val motions: List<DumbGestureMotionUiState>,
    /** False before Android O, as holding a finger still requires stroke continuation. */
    val isAddWaitVisible: Boolean,
)

/** The finger selected in the [DumbGestureDialog], among all fingers of the gesture. */
internal data class DumbGestureFingerUiState(
    val count: Int,
    val selectedIndex: Int,
    val indexesInError: Set<Int>,
    /** The delay before the press of the finger, in milliseconds. */
    val startTimeMs: String,
    /** False for the first finger, always starting the gesture. */
    val isStartTimeEditable: Boolean,
    /** False for the first finger, as a gesture always keeps a finger. */
    val isDeletable: Boolean,
    /** The time at which the finger is released, over the maximum duration of a gesture. */
    val durationDescription: String,
    val durationError: Boolean,
)

/** A motion of the selected finger. Its fields are displayed only while it is expanded. */
internal sealed interface DumbGestureMotionUiState {
    val id: Identifier
    val isExpanded: Boolean
    /** Summary of the motion, displayed while it is collapsed. */
    val description: String
    val isInError: Boolean

    /** A motion between the press and the release, that can be moved among the others or deleted. */
    sealed interface Intermediate : DumbGestureMotionUiState {
        val canMoveUp: Boolean
        val canMoveDown: Boolean
    }

    data class Press(
        override val id: Identifier,
        override val isExpanded: Boolean,
        override val description: String,
        val positionX: String,
        val positionY: String,
    ) : DumbGestureMotionUiState {
        override val isInError: Boolean = false
    }

    data class Move(
        override val id: Identifier,
        override val isExpanded: Boolean,
        override val description: String,
        override val isInError: Boolean,
        override val canMoveUp: Boolean,
        override val canMoveDown: Boolean,
        val positionX: String,
        val positionY: String,
        val durationMs: String,
    ) : Intermediate

    data class Wait(
        override val id: Identifier,
        override val isExpanded: Boolean,
        override val description: String,
        override val isInError: Boolean,
        override val canMoveUp: Boolean,
        override val canMoveDown: Boolean,
        val durationMs: String,
    ) : Intermediate

    /** The release has nothing to configure, it is never expanded. */
    data class Release(
        override val id: Identifier,
        override val description: String,
    ) : DumbGestureMotionUiState {
        override val isExpanded: Boolean = false
        override val isInError: Boolean = false
    }
}
