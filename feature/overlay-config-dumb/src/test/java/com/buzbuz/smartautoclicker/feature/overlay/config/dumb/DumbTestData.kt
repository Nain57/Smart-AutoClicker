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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb

import android.graphics.Point

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFinger
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFingerMotion
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario

internal val TEST_SCENARIO_ID = Identifier(id = 1L)

internal fun testDumbScenario(
    name: String = "Scenario",
    actions: List<DumbAction> = listOf(testDumbClick()),
    repeatCount: Int = 1,
    isRepeatInfinite: Boolean = false,
    maxDurationMin: Int = 1,
    isDurationInfinite: Boolean = true,
    randomize: Boolean = false,
): DumbScenario =
    DumbScenario(
        id = TEST_SCENARIO_ID,
        name = name,
        dumbActions = actions,
        repeatCount = repeatCount,
        isRepeatInfinite = isRepeatInfinite,
        maxDurationMin = maxDurationMin,
        isDurationInfinite = isDurationInfinite,
        randomize = randomize,
    )

/** A click, invalid when [name] is empty. */
internal fun testDumbClick(id: Long = 1L, name: String = "Click"): DumbAction.DumbClick =
    DumbAction.DumbClick(
        id = Identifier(id = id),
        scenarioId = TEST_SCENARIO_ID,
        name = name,
        repeatCount = 1,
        isRepeatInfinite = false,
        repeatDelayMs = 0,
        position = Point(),
        pressDurationMs = 50,
    )

/** A pause, invalid when [name] is empty. */
internal fun testDumbPause(id: Long = 2L, name: String = "Pause"): DumbAction.DumbPause =
    DumbAction.DumbPause(
        id = Identifier(id = id),
        scenarioId = TEST_SCENARIO_ID,
        name = name,
        pauseDurationMs = 1000,
    )

/** A gesture with the given fingers, invalid when [name] is empty. */
internal fun testDumbGesture(
    vararg fingers: DumbGestureFinger,
    id: Long = 3L,
    name: String = "Gesture",
): DumbAction.DumbGesture =
    DumbAction.DumbGesture(
        id = Identifier(id = id),
        scenarioId = TEST_SCENARIO_ID,
        name = name,
        repeatCount = 1,
        isRepeatInfinite = false,
        repeatDelayMs = 0,
        fingers = fingers.toList(),
    )

/** A finger with the given motions, between a press with the id [id] * 10 and a release with the id [id] * 10 + 9. */
internal fun testDumbGestureFinger(
    id: Long,
    vararg motions: DumbGestureFingerMotion,
    startTimeMs: Long = 0,
): DumbGestureFinger =
    DumbGestureFinger(
        id = Identifier(id = id),
        startTimeMs = startTimeMs,
        motions = listOf(testDumbPress(id * 10)) + motions + testDumbRelease(id * 10 + 9),
    )

internal fun testDumbPress(id: Long, position: Point = Point(540, 1800)): DumbGestureFingerMotion.Press =
    DumbGestureFingerMotion.Press(id = Identifier(id = id), position = position)

internal fun testDumbMove(id: Long, position: Point = Point(540, 600), durationMs: Long = 300): DumbGestureFingerMotion.Move =
    DumbGestureFingerMotion.Move(id = Identifier(id = id), position = position, durationMs = durationMs)

internal fun testDumbWait(id: Long, durationMs: Long = 200): DumbGestureFingerMotion.Wait =
    DumbGestureFingerMotion.Wait(id = Identifier(id = id), durationMs = durationMs)

internal fun testDumbRelease(id: Long): DumbGestureFingerMotion.Release =
    DumbGestureFingerMotion.Release(id = Identifier(id = id))
