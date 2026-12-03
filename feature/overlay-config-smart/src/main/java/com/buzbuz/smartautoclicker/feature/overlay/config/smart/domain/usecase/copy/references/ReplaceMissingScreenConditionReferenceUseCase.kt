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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.Notification
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SetText
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import javax.inject.Inject


class ReplaceMissingScreenConditionReferenceUseCase @Inject constructor() {

    /** Returns null if the action type can't reference a screen condition, or if the reference isn't found. */
    operator fun invoke(
        action: Action,
        missingReference: MissingCopyReference.ScreenConditionReference,
        replacement: ScreenCondition,
    ): Action? = action.replaceScreenConditionReference(missingReference, replacement)

    private fun Action.replaceScreenConditionReference(
        missingReference: MissingCopyReference.ScreenConditionReference,
        replacement: ScreenCondition,
    ): Action? {

        when (this) {
            is Click -> {
                val newClick = copy(
                    position = position?.replaceConditionId(missingReference.conditionId, replacement.id),
                    offset = offset?.replaceConditionId(missingReference.conditionId, replacement.id),
                )
                if (newClick != this) return newClick

                Log.e(TAG, "Can't replace, can't find missing reference to replace")
                return null
            }

            is Gesture -> return replaceScreenConditionReference(missingReference, replacement)

            is ChangeCounter -> {
                val value = operationValue as? CounterOperationValue.Condition
                val target = value?.target
                if (value != null && target is ConditionTarget.Specific &&
                    target.conditionId == missingReference.conditionId) {
                    return copy(operationValue = value.copy(target = ConditionTarget.Specific(replacement.id)))
                }

                Log.e(TAG, "Can't replace, can't find missing reference to replace")
                return null
            }

            is Intent,
            is Notification,
            is Pause,
            is SetText,
            is SystemAction,
            is ToggleEvent -> {
                Log.e(TAG, "Can't replace, action type is not supported.")
                return null
            }
        }
    }

    private fun Gesture.replaceScreenConditionReference(
        missingReference: MissingCopyReference.ScreenConditionReference,
        replacement: ScreenCondition,
    ): Gesture = copy(fingers = fingers.map { finger ->
        finger.copy(motions = finger.motions.map { motion ->
            when (motion) {
                is GestureFingerMotion.Press -> motion.copy(
                    position = motion.position.replaceConditionId(missingReference.conditionId, replacement.id),
                    offset = motion.offset.replaceConditionId(missingReference.conditionId, replacement.id),
                )

                is GestureFingerMotion.Move -> motion.copy(
                    position = motion.position.replaceConditionId(missingReference.conditionId, replacement.id),
                    offset = motion.offset.replaceConditionId(missingReference.conditionId, replacement.id),
                )

                is GestureFingerMotion.Wait,
                is GestureFingerMotion.Release -> motion
            }
        })
    })

    private fun Position.replaceConditionId(oldId: Identifier, newId: Identifier): Position =
        when (this) {
            is Position.Condition ->
                if (target == ConditionTarget.Specific(oldId)) copy(target = ConditionTarget.Specific(newId)) else this
            is Position.Coordinates -> this
        }
}

private const val TAG = "ReplaceMissingScreenConditionReferenceUseCase"