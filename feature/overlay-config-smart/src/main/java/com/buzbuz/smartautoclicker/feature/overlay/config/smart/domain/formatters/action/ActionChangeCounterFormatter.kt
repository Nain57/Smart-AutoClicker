/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action

import android.content.Context
import androidx.annotation.DrawableRes
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getConditionOperandDisplayString
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toEffectDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toNaturalDisplayString
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.ConditionPositionTypeDropdownItem


@DrawableRes
internal fun getChangeCounterIconRes(): Int =
    R.drawable.ic_action_change_counter

internal fun ChangeCounter.getDescription(context: Context, parent: Event?, inError: Boolean): String =
    if (inError) context.getString(R.string.item_change_counter_details_error)
    else operation.toEffectDescription(
        context = context,
        counterName = counterName.trim(),
        operand = when (val value = operationValue) {
            is CounterOperationValue.Condition -> context.getConditionOperandDisplayString(
                conditionName = when (val target = value.target) {
                    ConditionTarget.FirstDetected -> context.getString(R.string.item_condition_target_first_detected)
                    is ConditionTarget.Specific -> parent?.conditions?.find { it.id == target.conditionId }?.name
                    null -> null
                },
                positionTypeName = ConditionPositionTypeDropdownItem(value.positionType).title,
            )
            else -> value.toNaturalDisplayString()
        },
    )

internal fun CounterOperandUiItem.toDisplayValue(context: Context): String =
    when (this) {
        is CounterOperandUiItem.CounterValue -> counter?.counterName ?: "?"
        is CounterOperandUiItem.StaticValue -> value.toNaturalDisplayString()
        is CounterOperandUiItem.ConditionValue ->
            context.getConditionOperandDisplayString(
                conditionName =
                    if (isFirstDetected) context.getString(R.string.item_condition_target_first_detected)
                    else condition?.name,
                positionTypeName = positionType.title,
            )
    }
