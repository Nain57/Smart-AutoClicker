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
package com.buzbuz.smartautoclicker.core.common.actions.internal.gesture.builder

import android.graphics.Point
import android.util.Log

import com.buzbuz.smartautoclicker.core.common.actions.gesture.builder.ResolvedFingerBuilder
import com.buzbuz.smartautoclicker.core.common.actions.internal.gesture.ktx.randomizedDurationMs
import com.buzbuz.smartautoclicker.core.common.actions.internal.gesture.ktx.randomizedPosition
import com.buzbuz.smartautoclicker.core.common.actions.model.FIRST_FINGER_INDEX
import com.buzbuz.smartautoclicker.core.common.actions.model.ResolvedFinger
import com.buzbuz.smartautoclicker.core.common.actions.model.ResolvedSegment

import kotlin.random.Random


/**
 * Implementation of [ResolvedFingerBuilder].
 *
 * @param index the position of the finger in its gesture.
 * @param startTimeMs the delay between the start of the gesture and the press of this finger.
 * @param random the source for the randomization of positions and durations, or null for exact values.
 * @param supportsStrokeContinuation true when the Android version allows a finger to be kept down between two strokes.
 */
internal class ResolvedFingerBuilderImpl(
    private val index: Int,
    startTimeMs: Long,
    private val random: Random?,
    private val supportsStrokeContinuation: Boolean,
) : ResolvedFingerBuilder {

    private val segments = mutableListOf<ResolvedSegment>()
    private var currentTimeMs: Long = startTimeMs.coerceAtLeast(0L)
    private var currentPosition: Point? = null
    private var isReleased: Boolean = false
    private var isInvalid: Boolean = false
    private var isHeld: Boolean = false

    override fun press(position: Point, holdMs: Long): ResolvedFingerBuilder = apply {
        if (currentPosition != null || isReleased) {
            invalidate("it presses more than once")
            return@apply
        }

        val pressPosition = random.randomizedPosition(position)
        currentPosition = pressPosition
        if (holdMs <= 0L) return@apply

        val resolvedDurationMs = random.randomizedDurationMs(holdMs)
        segments.add(ResolvedSegment(currentTimeMs, currentTimeMs + resolvedDurationMs, pressPosition, pressPosition))
        currentTimeMs += resolvedDurationMs
    }

    override fun move(position: Point, durationMs: Long): ResolvedFingerBuilder = apply {
        val from = currentPositionOrInvalidate() ?: return@apply
        val to = random.randomizedPosition(position)
        val resolvedDurationMs = random.randomizedDurationMs(durationMs)

        segments.add(ResolvedSegment(currentTimeMs, currentTimeMs + resolvedDurationMs, from, to))
        currentTimeMs += resolvedDurationMs
        currentPosition = to
    }

    override fun wait(durationMs: Long): ResolvedFingerBuilder = apply {
        val position = currentPositionOrInvalidate() ?: return@apply
        if (!supportsStrokeContinuation) {
            Log.i(TAG, "Skipping wait motion of finger $index, not supported on this Android version")
            return@apply
        }

        val resolvedDurationMs = random.randomizedDurationMs(durationMs)

        segments.add(ResolvedSegment(currentTimeMs, currentTimeMs + resolvedDurationMs, position, position))
        currentTimeMs += resolvedDurationMs
    }

    override fun release(hold: Boolean): ResolvedFingerBuilder = apply {
        if (currentPositionOrInvalidate() == null) return@apply
        isReleased = true
        if (!hold) return@apply

        when {
            !supportsStrokeContinuation ->
                Log.i(TAG, "Skipping hold of finger $index, not supported on this Android version")
            index != FIRST_FINGER_INDEX ->
                Log.i(TAG, "Skipping hold of finger $index, only the first finger of a gesture can be held")
            else ->
                isHeld = true
        }
    }

    override fun build(): ResolvedFinger? {
        if (isInvalid) return null
        if (currentPosition == null || !isReleased) {
            invalidate("it does not press and release exactly once")
            return null
        }

        // Nothing but a press and a release: a simple tap, held long enough to be detected as such.
        if (segments.isEmpty()) {
            segments.add(
                ResolvedSegment(currentTimeMs, currentTimeMs + TAP_DURATION_MS, currentPosition!!, currentPosition!!)
            )
        }

        return ResolvedFinger(index, segments.toList(), isHeld)
    }

    private fun currentPositionOrInvalidate(): Point? {
        val position = currentPosition
        when {
            position == null -> invalidate("it moves before pressing")
            isReleased -> invalidate("it moves or releases after releasing")
            else -> return position
        }
        return null
    }

    private fun invalidate(reason: String) {
        if (!isInvalid) Log.i(TAG, "Can't resolve finger $index, $reason")
        isInvalid = true
    }
}

/** Duration of a finger pressing and releasing without moving. Matches the platform tap timeout. */
private const val TAP_DURATION_MS = 100L

private const val TAG = "ResolvedFingerBuilder"
