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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.action.position.canBeTargeted
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.getCommonOperator

import javax.inject.Inject

/** The edition of the position of a click or of a gesture motion, shared by their configuration dialogs. */
class EditGesturePositionUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
    private val displayConfigManager: DisplayConfigManager,
) {

    /**
     * True if the user must pick the condition to click on when the position is set on a condition. When all
     * conditions are joined with OR, the first detected condition is used by default, the user can still pick one.
     */
    fun isConditionSelectionRequired(): Boolean {
        val conditions = editionRepository.editionState.getEditedEventConditions<Condition>().orEmpty()
        return conditions.size < 2 || conditions.getCommonOperator() != OR
    }

    /**
     * @return [position] with a new x coordinate. A missing position, or one on a condition, is replaced by coordinates
     * with y at 0.
     */
    fun setX(position: Position?, x: CoordinatesValue): Position.Coordinates =
        (position as? Position.Coordinates)?.copy(x = x)
            ?: Position.Coordinates(x = x, y = CoordinatesValue.Literal(0))

    /**
     * @return [position] with a new y coordinate. A missing position, or one on a condition, is replaced by coordinates
     * with x at 0.
     */
    fun setY(position: Position?, y: CoordinatesValue): Position.Coordinates =
        (position as? Position.Coordinates)?.copy(y = y)
            ?: Position.Coordinates(x = CoordinatesValue.Literal(0), y = y)

    /** @return [offset] as coordinates to be edited, with both at 0 if it is missing or isn't coordinates. */
    fun getOffsetCoordinates(offset: Position?): Position.Coordinates =
        offset as? Position.Coordinates
            ?: Position.Coordinates(x = CoordinatesValue.Literal(0), y = CoordinatesValue.Literal(0))

    /**
     * @return the condition of the edited event that [position] is on, the reference of its offset. Null if it isn't on
     * a specific condition: the first detected one is only known during the detection.
     */
    fun getTargetedCondition(position: Position?): ScreenCondition? {
        val target = (position as? Position.Condition)?.target as? ConditionTarget.Specific ?: return null
        return editionRepository.editionState.getEditedEventScreenConditions()
            ?.find { it.id == target.conditionId && it.canBeTargeted() }
    }

    /** @return the center of the screen, the position used when it stops being on a condition. */
    fun getScreenCenter(): Position.Coordinates {
        val displaySize = displayConfigManager.displayConfig.sizePx
        return Position.Coordinates(
            x = CoordinatesValue.Literal(displaySize.x / 2),
            y = CoordinatesValue.Literal(displaySize.y / 2),
        )
    }
}
