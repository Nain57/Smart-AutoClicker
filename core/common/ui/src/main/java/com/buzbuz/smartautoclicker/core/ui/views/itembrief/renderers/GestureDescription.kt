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
package com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers

import android.graphics.Bitmap
import android.graphics.PointF

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier

/**
 * A gesture to render, with all waypoint positions already resolved to screen coordinates.
 * Whatever its source (a live recording, a stored action, an edition in progress), a gesture must be
 * expressed with those types to be displayed.
 */
data class GestureDescription(
    val fingers: List<GestureFingerPath>,
    val totalDurationMs: Long,
)

data class GestureFingerPath(
    val waypoints: List<GestureWaypoint>,
    val startTimeMs: Long = 0L,
    val durationMs: Long = 0L,
    val animationSegments: List<GestureAnimationSegment> = emptyList(),
    /** True if the finger stays pressed on its last waypoint once the gesture is completed. */
    val isHeld: Boolean = false,
)

data class GestureWaypoint(
    val position: PointF,
    val isEditable: Boolean = true,
    /** Identifier of the gesture motion this waypoint originates from, if any. Used to map an edition back to it. */
    val motionId: Identifier? = null,
    /** The condition this waypoint position is taken from, if any. */
    val condition: GestureWaypointCondition? = null,
)

/** How the condition a waypoint position is taken from is displayed. */
data class GestureWaypointCondition(
    /** Drawn at its size behind the waypoint, centered on it. */
    val bitmap: Bitmap? = null,
    /** Drawn at the bottom of the waypoint outer circle, ellipsized if too long. */
    val label: String? = null,
)

sealed class GestureAnimationSegment {
    abstract val durationMs: Long
    data class Move(val fromWpIdx: Int, val toWpIdx: Int, override val durationMs: Long) : GestureAnimationSegment()
    data class Wait(val wpIdx: Int, override val durationMs: Long) : GestureAnimationSegment()
}
