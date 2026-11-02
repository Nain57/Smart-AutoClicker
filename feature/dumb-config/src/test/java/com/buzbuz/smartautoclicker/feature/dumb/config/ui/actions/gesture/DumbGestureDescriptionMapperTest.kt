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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.gesture

import android.graphics.Point
import android.graphics.PointF
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFinger
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureAnimationSegment
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureDescription
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureFingerPath
import com.buzbuz.smartautoclicker.core.ui.views.itembrief.renderers.GestureWaypoint
import com.buzbuz.smartautoclicker.feature.dumb.config.testDumbGesture
import com.buzbuz.smartautoclicker.feature.dumb.config.testDumbGestureFinger
import com.buzbuz.smartautoclicker.feature.dumb.config.testDumbMove
import com.buzbuz.smartautoclicker.feature.dumb.config.testDumbPress
import com.buzbuz.smartautoclicker.feature.dumb.config.testDumbRelease
import com.buzbuz.smartautoclicker.feature.dumb.config.testDumbWait

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbGestureDescriptionMapperTest {

    @Test
    fun noFingers_emptyDescription() {
        assertEquals(GestureDescription(fingers = emptyList(), totalDurationMs = 0), testDumbGesture().toGestureDescription())
    }

    @Test
    fun pressAndRelease_singleWaypointWithoutDuration() {
        assertEquals(
            GestureDescription(
                fingers = listOf(GestureFingerPath(waypoints = listOf(waypoint(10L, 540, 1800)))),
                totalDurationMs = 0,
            ),
            testDumbGesture(testDumbGestureFinger(id = 1L)).toGestureDescription(),
        )
    }

    @Test
    fun movesAndWaits_waypointsAndSegmentsInOrder() {
        val gesture = testDumbGesture(
            testDumbGestureFinger(
                id = 1L,
                testDumbMove(id = 11L, position = Point(540, 600), durationMs = 300),
                testDumbWait(id = 12L, durationMs = 200),
                testDumbMove(id = 13L, position = Point(100, 600), durationMs = 100),
            ),
        )

        assertEquals(
            GestureDescription(
                fingers = listOf(
                    GestureFingerPath(
                        waypoints = listOf(waypoint(10L, 540, 1800), waypoint(11L, 540, 600), waypoint(13L, 100, 600)),
                        startTimeMs = 0,
                        durationMs = 600,
                        animationSegments = listOf(
                            GestureAnimationSegment.Move(fromWpIdx = 0, toWpIdx = 1, durationMs = 300),
                            GestureAnimationSegment.Wait(wpIdx = 1, durationMs = 200),
                            GestureAnimationSegment.Move(fromWpIdx = 1, toWpIdx = 2, durationMs = 100),
                        ),
                    ),
                ),
                totalDurationMs = 600,
            ),
            gesture.toGestureDescription(),
        )
    }

    @Test
    fun waitBeforeAnyWaypoint_ignored() {
        val gesture = testDumbGesture(
            DumbGestureFinger(
                id = Identifier(id = 1L),
                startTimeMs = 0,
                motions = listOf(testDumbWait(id = 1L), testDumbPress(id = 2L), testDumbRelease(id = 3L)),
            ),
        )

        val path = gesture.toGestureDescription().fingers.single()

        assertEquals(emptyList<GestureAnimationSegment>(), path.animationSegments)
        assertEquals(0L, path.durationMs)
    }

    @Test
    fun multipleFingers_totalDurationIsTheLastFingerEnd() {
        val gesture = testDumbGesture(
            testDumbGestureFinger(id = 1L, testDumbMove(id = 11L, durationMs = 500)),
            testDumbGestureFinger(id = 2L, testDumbMove(id = 21L, durationMs = 300), startTimeMs = 400),
        )

        val description = gesture.toGestureDescription()

        assertEquals(listOf(0L, 400L), description.fingers.map { it.startTimeMs })
        assertEquals(listOf(500L, 300L), description.fingers.map { it.durationMs })
        assertEquals(700L, description.totalDurationMs)
    }

    @Test
    fun noEditableMotion_allWaypointsEditable() {
        val gesture = testDumbGesture(testDumbGestureFinger(id = 1L, testDumbMove(id = 11L)))

        assertEquals(
            listOf(true, true),
            gesture.toGestureDescription().fingers.flatMap { it.waypoints }.map { it.isEditable },
        )
    }

    @Test
    fun singleEditableMotion_onlyItsWaypointIsEditable() {
        val gesture = testDumbGesture(
            testDumbGestureFinger(id = 1L, testDumbMove(id = 11L)),
            testDumbGestureFinger(id = 2L, testDumbMove(id = 21L)),
        )

        val waypoints = gesture.toGestureDescription(singleEditableMotionId = Identifier(id = 21L))
            .fingers.flatMap { it.waypoints }

        assertEquals(
            listOf(10L to false, 11L to false, 20L to false, 21L to true),
            waypoints.map { checkNotNull(it.motionId).databaseId to it.isEditable },
        )
    }
}

private fun waypoint(motionId: Long, x: Int, y: Int): GestureWaypoint =
    GestureWaypoint(
        position = PointF(x.toFloat(), y.toFloat()),
        isEditable = true,
        motionId = Identifier(id = motionId),
    )
