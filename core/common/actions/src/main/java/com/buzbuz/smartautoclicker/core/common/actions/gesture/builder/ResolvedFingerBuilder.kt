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
package com.buzbuz.smartautoclicker.core.common.actions.gesture.builder

import android.graphics.Point

import com.buzbuz.smartautoclicker.core.common.actions.model.ResolvedFinger

/**
 * Places the motions of a finger on the gesture timeline, resolving and randomizing every position and duration once
 * and for all.
 *
 * Feed it the motions of the finger in order, from its press to its release, then call [build]. A finger touches the
 * screen once: pressing or releasing more than once, or moving while not touching the screen, invalidates it.
 *
 * Obtain one from [AndroidGestureBuilder.newFinger], so that the randomization and the Android version specific
 * behaviours are consistent with the gesture being built.
 */
interface ResolvedFingerBuilder {

    /**
     * The finger touches the screen at [position] and stays there for [holdMs]. Must be called first, and only once.
     *
     * Unlike [wait], this initial hold does not need stroke continuation: it is the duration of the very first stroke
     * of the finger, so it is honoured on every Android version.
     */
    fun press(position: Point, holdMs: Long = 0L): ResolvedFingerBuilder

    /** The finger slides from its current position to [position] in [durationMs]. */
    fun move(position: Point, durationMs: Long): ResolvedFingerBuilder

    /**
     * The finger stays still at its current position for [durationMs]. Holding a finger requires stroke
     * continuation, so this is skipped on the Android versions without it.
     */
    fun wait(durationMs: Long): ResolvedFingerBuilder

    /**
     * The finger leaves the screen at its current position. Must be called last, and only once.
     *
     * @param hold true to keep the pointer down on the screen once the gesture is over instead of lifting it. Holding
     * requires stroke continuation, and only the first finger of a gesture can be held: the request is dropped
     * otherwise, and the finger is released as usual.
     */
    fun release(hold: Boolean = false): ResolvedFingerBuilder

    /** @return the finger placed on the timeline, or null if its motions are not a valid touch sequence. */
    fun build(): ResolvedFinger?
}
