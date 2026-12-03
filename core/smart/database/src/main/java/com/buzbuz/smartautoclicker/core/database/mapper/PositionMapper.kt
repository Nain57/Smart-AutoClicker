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
package com.buzbuz.smartautoclicker.core.database.mapper

import android.util.Log

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.database.entity.ConditionTargetType
import com.buzbuz.smartautoclicker.core.database.entity.CoordinatesType
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerMotionEntity
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.action.position.literal
import com.buzbuz.smartautoclicker.core.domain.model.action.position.counter


internal fun Position.xCoordinatesType(): CoordinatesType = when (this) {
    is Position.Condition -> CoordinatesType.CONDITION
    is Position.Coordinates -> x.toCoordinatesType()
}

internal fun Position.yCoordinatesType(): CoordinatesType = when (this) {
    is Position.Condition -> CoordinatesType.CONDITION
    is Position.Coordinates -> y.toCoordinatesType()
}

internal fun Position.xLiteral(): Int? =
    (this as? Position.Coordinates)?.x?.literal()

internal fun Position.xCounter(): String? =
    (this as? Position.Coordinates)?.x?.counter()

internal fun Position.yLiteral(): Int? =
    (this as? Position.Coordinates)?.y?.literal()

internal fun Position.yCounter(): String? =
    (this as? Position.Coordinates)?.y?.counter()

internal fun Position.conditionTargetType(): ConditionTargetType? =
    (this as? Position.Condition)?.target?.toConditionTargetType()

internal fun ConditionTarget.toConditionTargetType(): ConditionTargetType =
    when (this) {
        ConditionTarget.FirstDetected -> ConditionTargetType.FIRST_DETECTED
        is ConditionTarget.Specific -> ConditionTargetType.SPECIFIC
    }

/** @return the identifier of the condition targeted by this position, if it is a [ConditionTarget.Specific]. */
internal fun Position.targetedConditionId(): Identifier? =
    ((this as? Position.Condition)?.target as? ConditionTarget.Specific)?.conditionId

internal fun GestureFingerMotionEntity.isOnCondition(): Boolean =
    xCoordinateType == CoordinatesType.CONDITION && yCoordinateType == CoordinatesType.CONDITION

internal fun GestureFingerMotionEntity.toDomainConditionPosition(cleanIds: Boolean): Position.Condition {
    val specificId = conditionId
    val target = when {
        conditionTargetType == ConditionTargetType.SPECIFIC && specificId != null ->
            ConditionTarget.Specific(Identifier(id = specificId, asTemporary = cleanIds))
        conditionTargetType == ConditionTargetType.SPECIFIC -> {
            Log.w(TAG, "Specific condition target without condition id for motion $id, using first detected")
            ConditionTarget.FirstDetected
        }
        else -> ConditionTarget.FirstDetected
    }

    return Position.Condition(target = target)
}

private const val TAG = "PositionMapper"
