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
package com.buzbuz.smartautoclicker.core.dumb.domain.model

import android.graphics.Point
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbActionDurationTests {

    private fun newClick(
        pressDurationMs: Long = 65L,
        repeatCount: Int = 3,
        isRepeatInfinite: Boolean = false,
        repeatDelayMs: Long = 150L,
    ): DumbAction.DumbClick =
        DumbAction.DumbClick(
            id = Identifier(databaseId = 1L),
            scenarioId = Identifier(databaseId = 2L),
            name = "Click",
            priority = 0,
            repeatCount = repeatCount,
            isRepeatInfinite = isRepeatInfinite,
            repeatDelayMs = repeatDelayMs,
            position = Point(10, 20),
            pressDurationMs = pressDurationMs,
        )

    private fun newPause(pauseDurationMs: Long = 15_000L): DumbAction.DumbPause =
        DumbAction.DumbPause(
            id = Identifier(databaseId = 3L),
            scenarioId = Identifier(databaseId = 2L),
            name = "Pause",
            priority = 1,
            pauseDurationMs = pauseDurationMs,
        )

    private fun newGesture(
        waitDurationMs: Long = 300L,
        repeatCount: Int = 1,
        isRepeatInfinite: Boolean = false,
        repeatDelayMs: Long = 0L,
    ): DumbAction.DumbGesture =
        DumbAction.DumbGesture(
            id = Identifier(databaseId = 4L),
            scenarioId = Identifier(databaseId = 2L),
            name = "Gesture",
            priority = 2,
            repeatCount = repeatCount,
            isRepeatInfinite = isRepeatInfinite,
            repeatDelayMs = repeatDelayMs,
            fingers = listOf(
                DumbGestureFinger(
                    id = Identifier(databaseId = 5L),
                    startTimeMs = 0L,
                    motions = listOf(
                        DumbGestureFingerMotion.Press(
                            id = Identifier(databaseId = 6L),
                            position = Point(0, 0),
                        ),
                        DumbGestureFingerMotion.Wait(
                            id = Identifier(databaseId = 7L),
                            durationMs = waitDurationMs,
                        ),
                        DumbGestureFingerMotion.Release(id = Identifier(databaseId = 8L)),
                    ),
                ),
            ),
        )

    private fun newScenario(
        actions: List<DumbAction>,
        repeatCount: Int = 3,
        isRepeatInfinite: Boolean = false,
    ): DumbScenario =
        DumbScenario(
            id = Identifier(databaseId = 2L),
            name = "Scenario",
            dumbActions = actions,
            repeatCount = repeatCount,
            isRepeatInfinite = isRepeatInfinite,
            maxDurationMin = 1,
            isDurationInfinite = true,
            randomize = false,
        )

    @Test
    fun clickDuration_isPressDuration() {
        assertEquals(65L, newClick().getConfiguredDurationMs())
    }

    @Test
    fun pauseDuration_isPauseDuration() {
        assertEquals(15_000L, newPause().getConfiguredDurationMs())
    }

    @Test
    fun gestureDuration_isGestureDuration() {
        assertEquals(300L, newGesture().getConfiguredDurationMs())
    }

    @Test
    fun clickTotalDuration_countsRepeatsAndDelays() {
        assertEquals(3 * (65L + 150L), newClick().getConfiguredTotalDurationMs())
    }

    @Test
    fun pauseTotalDuration_isPauseDuration() {
        assertEquals(15_000L, newPause().getConfiguredTotalDurationMs())
    }

    @Test
    fun infinitelyRepeatedAction_totalDurationIsNull() {
        assertNull(newClick(isRepeatInfinite = true).getConfiguredTotalDurationMs())
    }

    @Test
    fun scenarioLoopDuration_countsActionsWithoutScenarioRepeats() {
        val scenario = newScenario(
            actions = listOf(newClick(), newPause(), newGesture()),
            repeatCount = 3,
        )

        assertEquals(645L + 15_000L + 300L, scenario.getLoopDurationMs())
    }

    @Test
    fun scenarioRunDuration_countsActionsAndScenarioRepeats() {
        val scenario = newScenario(
            actions = listOf(newClick(), newPause(), newGesture()),
            repeatCount = 3,
        )

        assertEquals((645L + 15_000L + 300L) * 3, scenario.getEstimatedRunDurationMs())
    }

    @Test
    fun infinitelyRepeatedScenario_runDurationIsNull() {
        assertNull(newScenario(actions = listOf(newClick()), isRepeatInfinite = true).getEstimatedRunDurationMs())
    }

    @Test
    fun scenarioWithInfinitelyRepeatedAction_runDurationIsNull() {
        assertNull(
            newScenario(actions = listOf(newClick(isRepeatInfinite = true))).getEstimatedRunDurationMs()
        )
    }
}
