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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references

import android.util.Log
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import javax.inject.Inject

class ReplaceMissingEventToggleReferenceUseCase @Inject constructor() {

    /**
     * Replace all toggles of the action. The replacement is picked among the groups and events of the scenario, so it
     * fixes the missing references of both target kinds at once.
     *
     * @param replacement the new toggles of the action, targeting groups and events.
     * @return the updated action, or null if the action is not a [ToggleEvent].
     */
    operator fun invoke(
        action: Action,
        replacement: List<EventToggle>,
    ): Action? {
        if (action !is ToggleEvent) {
            Log.e(TAG, "Can't replace, action is not a ToggleEvent action.")
            return null
        }

        return action.copy(eventToggles = replacement)
    }
}

private const val TAG = "ReplaceMissingEventToggleReferenceUseCase"