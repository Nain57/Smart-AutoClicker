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
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.Notification
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SetText
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference

import javax.inject.Inject

class ReplaceMissingCounterReferenceUseCase @Inject constructor() {

    /** Returns null if the action type can't reference a counter. */
    operator fun invoke(
        action: Action,
        missingReference: MissingCopyReference.CounterReference,
        replacement: String,
    ): Action? = action.replaceCounterReference(missingReference.name, replacement)

    /** Returns null if the condition type can't reference a counter. */
    operator fun invoke(
        condition: Condition,
        missingReference: MissingCopyReference.CounterReference,
        replacement: String,
    ): Condition? = condition.replaceCounterReference(missingReference.name, replacement)

    private fun Action.replaceCounterReference(oldName: String, newName: String): Action? =
        when (this) {
            is ChangeCounter -> replaceCounterReference(oldName, newName)
            is Click -> replaceCounterReference(oldName, newName)
            is Gesture -> replaceCounterReference(oldName, newName)
            is Notification -> replaceCounterReference(oldName, newName)
            is SetText -> replaceCounterReference(oldName, newName)

            is Intent,
            is Pause,
            is SystemAction,
            is ToggleEvent -> {
                Log.e(TAG, "Can't replace counter reference, action type is not supported.")
                null
            }
        }

    private fun ChangeCounter.replaceCounterReference(oldName: String, newName: String): ChangeCounter =
        copy(
            counterName = if (counterName == oldName) newName else counterName,
            operationValue =
                if ((operationValue as? CounterOperationValue.Counter)?.counterName != oldName) operationValue
                else CounterOperationValue.Counter(newName),
        )

    private fun Click.replaceCounterReference(oldName: String, newName: String): Click =
        copy(
            position = position?.replaceCounterReference(oldName, newName),
            offset = offset?.replaceCounterReference(oldName, newName),
        )

    private fun Gesture.replaceCounterReference(oldName: String, newName: String): Gesture =
        copy(fingers = fingers.map { it.replaceCounterReference(oldName, newName) })

    private fun GestureFinger.replaceCounterReference(oldName: String, newName: String): GestureFinger =
        copy(motions = motions.map { it.replaceCounterReference(oldName, newName) })

    private fun GestureFingerMotion.replaceCounterReference(oldName: String, newName: String): GestureFingerMotion =
        when (this) {
            is GestureFingerMotion.Press -> copy(
                position = position.replaceCounterReference(oldName, newName),
                offset = offset.replaceCounterReference(oldName, newName),
            )
            is GestureFingerMotion.Move -> copy(
                position = position.replaceCounterReference(oldName, newName),
                offset = offset.replaceCounterReference(oldName, newName),
            )
            is GestureFingerMotion.Wait,
            is GestureFingerMotion.Release -> this
        }

    private fun Position.replaceCounterReference(oldName: String, newName: String): Position =
        when (this) {
            is Position.Condition -> this
            is Position.Coordinates -> replaceCounterReference(oldName, newName)
        }

    private fun Position.Coordinates.replaceCounterReference(
        oldName: String,
        newName: String,
    ): Position.Coordinates =
        copy(
            x = x.replaceCounterReference(oldName, newName),
            y = y.replaceCounterReference(oldName, newName),
        )

    private fun CoordinatesValue.replaceCounterReference(oldName: String, newName: String): CoordinatesValue =
        when (this) {
            is CoordinatesValue.Literal -> this
            is CoordinatesValue.Counter ->
                if (counterName == oldName) CoordinatesValue.Counter(newName)
                else this
        }

    private fun Notification.replaceCounterReference(oldName: String, newName: String): Notification =
        copy(messageText = messageText.replaceCounterName(oldName, newName))

    private fun SetText.replaceCounterReference(oldName: String, newName: String): SetText =
        copy(text = text.replaceCounterName(oldName, newName))

    private fun Condition.replaceCounterReference(oldName: String, newName: String): Condition? =
        when (this) {
            is TriggerCondition.OnCounterCountReached -> replaceCounterReference(oldName, newName)
            is ScreenCondition.Number -> replaceCounterReference(oldName, newName)

            is ScreenCondition.Color,
            is ScreenCondition.Image,
            is ScreenCondition.Text,
            is TriggerCondition.OnBroadcastReceived,
            is TriggerCondition.OnTimerReached -> {
                Log.e(TAG, "Can't replace counter reference, condition type is not supported.")
                null
            }
        }

    private fun TriggerCondition.OnCounterCountReached.replaceCounterReference(
        oldName: String,
        newName: String,
    ): TriggerCondition.OnCounterCountReached =
        copy(
            counterName = if (counterName == oldName) newName else counterName,
            counterValue =
                if ((counterValue as? CounterOperationValue.Counter)?.counterName != oldName) counterValue
                else CounterOperationValue.Counter(newName),
        )

    private fun ScreenCondition.Number.replaceCounterReference(
        oldName: String,
        newName: String,
    ): ScreenCondition.Number =
        copy(
            counterValue =
                if ((counterValue as? CounterOperationValue.Counter)?.counterName != oldName) counterValue
                else CounterOperationValue.Counter(newName),
        )
}

/** Replace all occurrences of `{oldName}` with `{newName}` in a counter-reference text template. */
private fun String.replaceCounterName(oldName: String, newName: String): String =
    replace(oldValue = "{$oldName}", newValue = "{$newName}")

private const val TAG = "ReplaceMissingCounterReferenceUseCase"
