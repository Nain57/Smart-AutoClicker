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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition

import android.content.Context

import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.EQUALS
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.GREATER
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.GREATER_OR_EQUALS
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.LOWER
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation.LOWER_OR_EQUALS
import com.buzbuz.smartautoclicker.core.ui.utils.formatDuration
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.TriggerConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toNaturalDisplayString
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getConditionIconRes

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Creates the [TriggerConditionUiItem] displaying a trigger condition in the Compose UI. */
class GetTriggerConditionUiItemUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /** @param isInError true if the condition must be displayed in error. Defaults to its completeness. */
    operator fun invoke(condition: TriggerCondition, isInError: Boolean = !condition.isComplete()): TriggerConditionUiItem =
        TriggerConditionUiItem(
            id = condition.id,
            name = condition.name,
            description = condition.getDescription(),
            icon = condition.getConditionIconRes(),
            isInError = isInError,
        )

    private fun TriggerCondition.getDescription(): String =
        when (this) {
            is TriggerCondition.OnBroadcastReceived -> context.getString(
                R.string.item_broadcast_received_details,
                toBroadcastActionDisplayName(),
            )

            is TriggerCondition.OnCounterCountReached -> context.getString(
                R.string.item_counter_reached_details,
                counterName,
                getComparisonOperationDisplayName(),
                counterValue.toNaturalDisplayString(),
            )

            is TriggerCondition.OnTimerReached -> context.getString(
                R.string.item_timer_reached_details,
                formatDuration(durationMs),
            )
        }

    private fun TriggerCondition.OnCounterCountReached.getComparisonOperationDisplayName(): String =
        when (comparisonOperation) {
            GREATER -> context.getString(R.string.comparison_operator_greater)
            GREATER_OR_EQUALS -> context.getString(R.string.comparison_operator_greater_or_equals)
            EQUALS -> context.getString(R.string.comparison_operator_equals)
            LOWER_OR_EQUALS -> context.getString(R.string.comparison_operator_lower_or_equals)
            LOWER -> context.getString(R.string.comparison_operator_lower)
        }
}

private fun TriggerCondition.OnBroadcastReceived.toBroadcastActionDisplayName(): String {
    val lastDotIndex = intentAction.lastIndexOf('.')

    return if (lastDotIndex != -1 && lastDotIndex != intentAction.lastIndex)
        intentAction.substring(lastDotIndex + 1)
    else intentAction
}
