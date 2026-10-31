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
package com.buzbuz.smartautoclicker.feature.dumb.config

import android.graphics.Point

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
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
