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
package com.buzbuz.smartautoclicker.core.database.serialization.unsupported

import android.os.Build
import android.util.Log
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerMotionType


internal fun CompleteScenario.filterUnsupportedFeatures(): CompleteScenario {
    // Holding a finger still requires stroke continuation, only available from Android O.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        Log.w(TAG, "Removing all gesture finger wait motions, not supported on this Android version.")
        return withoutGestureWaitMotions()
    }

    return this
}

private fun CompleteScenario.withoutGestureWaitMotions(): CompleteScenario =
    copy(
        eventGroups = eventGroups.map { completeGroup ->
            completeGroup.copy(
                events = completeGroup.events.map { completeEvent ->
                    completeEvent.copy(
                        actions = completeEvent.actions.map { completeAction ->
                            // A click wait motion is only there to hold its press duration, it is never continuing
                            // a stroke
                            if (completeAction.action.type == ActionType.CLICK) return@map completeAction

                            completeAction.copy(
                                gestureFingers = completeAction.gestureFingers.map { fingerWithMotions ->
                                    fingerWithMotions.copy(
                                        motions = fingerWithMotions.motions.filter { motion ->
                                            motion.motionType != GestureFingerMotionType.WAIT
                                        },
                                    )
                                },
                            )
                        },
                    )
                },
            )
        },
    )

private const val TAG = "UnsupportedFeaturesFilter"