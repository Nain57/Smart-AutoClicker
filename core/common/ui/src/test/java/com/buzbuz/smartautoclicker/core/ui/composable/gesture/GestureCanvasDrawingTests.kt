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
import android.os.Build

import androidx.compose.ui.geometry.Offset

import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureAnimationSegment
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureFingerPath
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureWaypoint

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Tests for [getTravelerPosition]. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GestureCanvasDrawingTests {

    // --- Empty animation ---

    @Test
    fun noSegments_isNull() {
        val path = fingerPath(segments = emptyList())

        assertNull(path.getTravelerPosition(0f))
        assertNull(path.getTravelerPosition(100f))
    }

    // --- Move ---

    @Test
    fun move_atStart_isOnTheFirstWaypoint() {
        val path = fingerPath(segments = listOf(GestureAnimationSegment.Move(0, 1, 100L)))

        assertEquals(FIRST, path.getTravelerPosition(0f))
    }

    @Test
    fun move_halfway_interpolatesBothAxes() {
        val path = fingerPath(segments = listOf(GestureAnimationSegment.Move(0, 1, 100L)))

        assertEquals(Offset(150f, 300f), path.getTravelerPosition(50f))
    }

    @Test
    fun move_atEnd_isOnTheTargetWaypoint() {
        val path = fingerPath(segments = listOf(GestureAnimationSegment.Move(0, 1, 100L)))

        assertEquals(SECOND, path.getTravelerPosition(100f))
    }

    @Test
    fun move_towardSmallerCoordinates_interpolatesBackward() {
        val path = fingerPath(segments = listOf(GestureAnimationSegment.Move(1, 0, 100L)))

        assertEquals(Offset(150f, 300f), path.getTravelerPosition(50f))
    }

    @Test
    fun move_withoutDuration_isOnTheTargetWaypoint() {
        val path = fingerPath(segments = listOf(GestureAnimationSegment.Move(0, 1, 0L)))

        assertEquals(SECOND, path.getTravelerPosition(0f))
    }

    @Test
    fun move_withUnknownWaypoint_isNull() {
        val fromUnknown = fingerPath(segments = listOf(GestureAnimationSegment.Move(9, 1, 100L)))
        val toUnknown = fingerPath(segments = listOf(GestureAnimationSegment.Move(0, 9, 100L)))

        assertNull(fromUnknown.getTravelerPosition(50f))
        assertNull(toUnknown.getTravelerPosition(50f))
    }

    // --- Wait ---

    @Test
    fun wait_staysOnItsWaypoint() {
        val path = fingerPath(segments = listOf(GestureAnimationSegment.Wait(1, 100L)))

        assertEquals(SECOND, path.getTravelerPosition(0f))
        assertEquals(SECOND, path.getTravelerPosition(50f))
        assertEquals(SECOND, path.getTravelerPosition(100f))
    }

    @Test
    fun wait_withUnknownWaypoint_isNull() {
        val path = fingerPath(segments = listOf(GestureAnimationSegment.Wait(9, 100L)))

        assertNull(path.getTravelerPosition(50f))
    }

    // --- Several segments ---

    @Test
    fun segments_timeIsRelativeToTheCurrentSegment() {
        val path = fingerPath(
            segments = listOf(
                GestureAnimationSegment.Move(0, 1, 100L),
                GestureAnimationSegment.Wait(1, 200L),
                GestureAnimationSegment.Move(1, 2, 100L),
            ),
        )

        assertEquals(SECOND, path.getTravelerPosition(200f))
        assertEquals(Offset(250f, 400f), path.getTravelerPosition(350f))
    }

    @Test
    fun segments_timeOnABoundary_belongsToTheEndingSegment() {
        val path = fingerPath(
            segments = listOf(
                GestureAnimationSegment.Wait(0, 100L),
                GestureAnimationSegment.Wait(1, 100L),
            ),
        )

        assertEquals(FIRST, path.getTravelerPosition(100f))
    }

    // --- Past the end ---

    @Test
    fun timePastTheEnd_isOnTheLastWaypoint() {
        val path = fingerPath(
            segments = listOf(
                GestureAnimationSegment.Move(0, 1, 100L),
                GestureAnimationSegment.Move(1, 2, 100L),
            ),
        )

        assertEquals(THIRD, path.getTravelerPosition(201f))
    }

    @Test
    fun timePastTheEnd_ignoresTheLastSegmentTarget() {
        val path = fingerPath(segments = listOf(GestureAnimationSegment.Move(0, 1, 100L)))

        assertEquals(THIRD, path.getTravelerPosition(500f))
    }

    @Test
    fun timePastTheEnd_withoutWaypoints_isNull() {
        val path = GestureFingerPath(
            waypoints = emptyList(),
            animationSegments = listOf(GestureAnimationSegment.Wait(0, 100L)),
        )

        assertNull(path.getTravelerPosition(500f))
    }

    private fun fingerPath(segments: List<GestureAnimationSegment>): GestureFingerPath =
        GestureFingerPath(
            waypoints = listOf(FIRST, SECOND, THIRD).map { GestureWaypoint(PointF(it.x, it.y)) },
            animationSegments = segments,
        )

    private companion object {
        val FIRST = Offset(100f, 200f)
        val SECOND = Offset(200f, 400f)
        val THIRD = Offset(300f, 400f)
    }
}
