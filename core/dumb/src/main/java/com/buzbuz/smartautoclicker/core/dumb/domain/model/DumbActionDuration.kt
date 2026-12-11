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

/**
 * The time this action takes for a single execution, in milliseconds, as defined by its configuration.
 *
 * This is an estimate: the actual execution time also depends on the system and the anti-detection randomization.
 */
fun DumbAction.getConfiguredDurationMs(): Long =
    when (this) {
        is DumbAction.DumbClick -> pressDurationMs
        is DumbAction.DumbGesture -> getDurationMs()
        is DumbAction.DumbPause -> pauseDurationMs
    }

/**
 * The time this action takes to be fully executed, all its repeats and their delays included, in milliseconds.
 *
 * @return the total duration, or null if the action repeats infinitely.
 */
fun DumbAction.getConfiguredTotalDurationMs(): Long? {
    val durationMs = getConfiguredDurationMs()
    if (this !is RepeatableWithDelay) return durationMs
    if (isRepeatInfinite) return null

    // The repeat delay is applied after every execution, including the last one.
    return repeatCount * (durationMs + repeatDelayMs)
}

/**
 * The estimated duration of a single loop of this scenario, in milliseconds: all its actions executed once.
 *
 * @return the loop duration, or null if it can't be estimated because of infinite action repeats.
 */
fun DumbScenario.getLoopDurationMs(): Long? {
    var loopDurationMs = 0L
    dumbActions.forEach { action ->
        loopDurationMs += action.getConfiguredTotalDurationMs() ?: return null
    }

    return loopDurationMs
}

/**
 * The estimated duration of a full run of this scenario, in milliseconds.
 *
 * @return the total duration, or null if it can't be estimated because of infinite repeats.
 */
fun DumbScenario.getEstimatedRunDurationMs(): Long? {
    val loopDurationMs = getLoopDurationMs() ?: return null
    if (isRepeatInfinite) return null

    return loopDurationMs * repeatCount
}
