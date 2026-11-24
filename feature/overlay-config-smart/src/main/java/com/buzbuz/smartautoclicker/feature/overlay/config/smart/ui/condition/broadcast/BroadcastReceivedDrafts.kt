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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast

import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition

/**
 * The values of the sources that are not selected, kept until the edition of the condition ends.
 * The edited condition only holds the values of the selected one.
 */
internal class BroadcastReceivedDrafts {

    private val drafts: MutableMap<BroadcastSource, TriggerCondition.OnBroadcastReceived> = mutableMapOf()

    /** @return the condition with the last values of this source, or without any if it was never selected. */
    fun switchSource(
        condition: TriggerCondition.OnBroadcastReceived,
        source: BroadcastSource,
    ): TriggerCondition.OnBroadcastReceived {
        if (condition.source == source) return condition

        drafts[condition.source] = condition
        val draft = drafts[source]

        return condition.copy(
            source = source,
            intentAction = draft?.intentAction.orEmpty(),
            appMessage = draft?.appMessage,
        )
    }
}

/** @return the condition with only the values used by its source, as it should be saved. */
internal fun TriggerCondition.OnBroadcastReceived.withSelectedSourceOnly(): TriggerCondition.OnBroadcastReceived =
    if (source.app != null) copy(intentAction = "")
    else copy(appMessage = null)
