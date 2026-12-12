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
package com.buzbuz.smartautoclicker.core.domain.model.action

/** Waiting delay after a broadcast intent, to avoid overflowing the system. */
const val INTENT_BROADCAST_DELAY_MS: Long = 100L
/** Waiting delay after a start activity intent, to avoid overflowing the system. */
const val INTENT_START_ACTIVITY_DELAY_MS: Long = 1_000L

/**
 * The time this action takes to be executed, in milliseconds, as defined by its configuration.
 *
 * Actions that only change the processing state (counters, event toggles...) are considered instantaneous.
 * This is an estimate: the actual execution time also depends on the system and the anti-detection randomization.
 */
fun Action.getConfiguredDurationMs(): Long =
    when (this) {
        is Click -> pressDuration ?: 0L
        is Gesture -> getDurationMs()
        is Pause -> pauseDuration ?: 0L
        is Intent -> if (isBroadcast) INTENT_BROADCAST_DELAY_MS else INTENT_START_ACTIVITY_DELAY_MS
        is ToggleEvent,
        is ChangeCounter,
        is Notification,
        is SystemAction,
        is SetText -> 0L
    }

/** The total time all these actions take to be executed, in milliseconds. See [getConfiguredDurationMs]. */
fun Iterable<Action>.getConfiguredTotalDurationMs(): Long =
    sumOf { it.getConfiguredDurationMs() }
