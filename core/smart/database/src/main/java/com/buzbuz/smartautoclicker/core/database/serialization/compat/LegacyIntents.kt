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
package com.buzbuz.smartautoclicker.core.database.serialization.compat

import com.buzbuz.smartautoclicker.core.database.entity.ActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.BroadcastSourceType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.IntentTargetType
import com.buzbuz.smartautoclicker.core.database.migrations.LEGACY_SYSTEM_BROADCASTS

/**
 * Converts a scenario serialized before the intent targets and broadcast sources, the same way the database migration
 * from v27 to v28 does it.
 *
 * @param advancedIntents the identifiers of the intent actions using the advanced configuration.
 */
internal fun CompleteScenario.withLegacyIntents(advancedIntents: Set<Long>): CompleteScenario =
    copy(
        eventGroups = eventGroups.map { completeGroup ->
            completeGroup.copy(
                events = completeGroup.events.map { completeEvent ->
                    completeEvent.copy(
                        conditions = completeEvent.conditions.map { condition -> condition.withLegacyBroadcastSource() },
                        actions = completeEvent.actions.map { completeAction ->
                            completeAction.copy(action = completeAction.action.withLegacyIntentTarget(advancedIntents))
                        },
                    )
                },
            )
        },
    )

/** The simple configuration could only start a component. */
internal fun getLegacyIntentTarget(
    isAdvanced: Boolean?,
    isBroadcast: Boolean?,
    componentName: String?,
): IntentTargetType =
    if (isAdvanced != true && isBroadcast != true && componentName != null) IntentTargetType.START_APP
    else IntentTargetType.RAW

internal fun getLegacyBroadcastSource(broadcastAction: String?): BroadcastSourceType =
    if (broadcastAction in LEGACY_SYSTEM_BROADCASTS) BroadcastSourceType.SYSTEM
    else BroadcastSourceType.RAW

private fun ActionEntity.withLegacyIntentTarget(advancedIntents: Set<Long>): ActionEntity =
    if (type != ActionType.INTENT) this
    else copy(
        intentTarget = getLegacyIntentTarget(
            isAdvanced = id in advancedIntents,
            isBroadcast = isBroadcast,
            componentName = componentName,
        ),
    )

private fun ConditionEntity.withLegacyBroadcastSource(): ConditionEntity =
    if (type != ConditionType.ON_BROADCAST_RECEIVED) this
    else copy(broadcastSource = getLegacyBroadcastSource(broadcastAction))
