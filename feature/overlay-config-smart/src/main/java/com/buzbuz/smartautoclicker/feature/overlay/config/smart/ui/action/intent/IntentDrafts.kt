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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent

import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget

/**
 * The values of the targets that are not selected, kept until the edition of the intent ends.
 * The edited intent only holds the values of the selected one.
 */
internal class IntentDrafts {

    private val drafts: MutableMap<IntentTarget, Intent> = mutableMapOf()

    /** @return the intent with the last values of this target, or without any if it was never selected. */
    fun switchTarget(intent: Intent, target: IntentTarget): Intent {
        if (intent.target == target) return intent

        drafts[intent.target] = intent
        val draft = drafts[target]

        return intent.copy(
            target = target,
            isBroadcast = draft?.isBroadcast ?: false,
            intentAction = draft?.intentAction,
            componentName = draft?.componentName,
            flags = draft?.flags,
            extras = draft?.extras,
            appMessage = draft?.appMessage,
        )
    }
}

/** @return the intent with only the values used by its target, as it should be saved. */
internal fun Intent.withSelectedTargetOnly(): Intent = when {
    target.app != null -> copy(
        isBroadcast = false,
        intentAction = null,
        componentName = null,
        flags = null,
    )
    target == IntentTarget.RAW -> copy(appMessage = null)
    else -> copy(isBroadcast = false, extras = null, appMessage = null)
}
