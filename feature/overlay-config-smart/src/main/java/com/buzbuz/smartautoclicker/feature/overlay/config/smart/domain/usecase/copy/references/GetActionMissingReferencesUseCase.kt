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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.actions.text.findCounterReferences
import com.buzbuz.smartautoclicker.core.domain.IRepository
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
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.ItemWithMissingReferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference

import javax.inject.Inject


/**
 * For a given Action, get all possible missing references to another item in the current scenario.
 */
class GetActionMissingReferencesUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
    private val smartRepository: IRepository,
) {

    suspend operator fun invoke(
        action: Action,
        eventsToCopy: List<Event> = emptyList(),
    ): ItemWithMissingReferences.ActionItem {

        // We want to check for conflict on the resulting list, allowing cross-referenced items within the same copy
        val copyResultEvents: Map<Identifier, Event> = buildMap {
            putAll(editionRepository.editionState.getAllEditedEvents().map { event -> event.id to event })
            putAll(eventsToCopy.map { event -> event.id to event })
        }

        val missingReferences = when (action) {
            is ChangeCounter -> action.getMissingReferences(copyResultEvents)
            is Click -> action.getMissingReferences(copyResultEvents)
            is Gesture -> action.getMissingReferences(copyResultEvents)
            is Notification -> action.getMissingReferences()
            is SetText -> action.getMissingReferences()
            is ToggleEvent -> action.getMissingReferences(copyResultEvents)

            // Nothing is referenced in those actions
            is Intent,
            is Pause,
            is SystemAction -> emptyList()
        }

        return ItemWithMissingReferences.ActionItem(
            item = action,
            missingReferences = missingReferences,
        )
    }

    private suspend fun ChangeCounter.getMissingReferences(
        copyResultEvents: Map<Identifier, Event>,
    ): List<MissingCopyReference> =
        buildList {
            if (editionRepository.editionState.getCounter(counterName) == null) {
                add(MissingCopyReference.CounterReference(counterName))
            }

            when (val value = operationValue) {
                is CounterOperationValue.Counter -> {
                    if (editionRepository.editionState.getCounter(value.counterName) == null) {
                        add(MissingCopyReference.CounterReference(value.counterName))
                    }
                }

                is CounterOperationValue.Condition ->
                    value.conditionId?.let { conditionId ->
                        getMissingConditionReference(copyResultEvents, eventId, conditionId)?.let(::add)
                    }

                is CounterOperationValue.Number -> Unit
            }
        }

    private suspend fun Click.getMissingReferences(copyResultEvents: Map<Identifier, Event>): List<MissingCopyReference> =
        listOfNotNull(position, offset).flatMap { clickPosition ->
            clickPosition.getMissingReference(copyResultEvents, eventId)
        }

    private suspend fun Gesture.getMissingReferences(copyResultEvents: Map<Identifier, Event>): List<MissingCopyReference> {
        val result = mutableListOf<MissingCopyReference>()
        fingers.forEach { finger ->
            finger.motions.forEach { motion ->
                val positions: List<Position> = when (motion) {
                    is GestureFingerMotion.Press -> listOf(motion.position, motion.offset)
                    is GestureFingerMotion.Move -> listOf(motion.position, motion.offset)
                    is GestureFingerMotion.Wait,
                    is GestureFingerMotion.Release -> emptyList()
                }

                positions.forEach { position ->
                    result.addAll(position.getMissingReference(copyResultEvents, eventId))
                }
            }
        }

        return result
    }

    private suspend fun Position.getMissingReference(
        copyResultEvents: Map<Identifier, Event>,
        eventId: Identifier,
    ): List<MissingCopyReference> {
        when (this) {
            is Position.Condition -> {
                val condId = conditionId ?: return emptyList()
                return listOfNotNull(getMissingConditionReference(copyResultEvents, eventId, condId))
            }

            is Position.Coordinates -> {
                val result = mutableListOf<MissingCopyReference>()
                listOf(x, y).forEach { coordinatesValue ->
                    if (coordinatesValue is CoordinatesValue.Counter) {
                        if (editionRepository.editionState.getCounter(coordinatesValue.counterName) == null) {
                            result.add(MissingCopyReference.CounterReference(coordinatesValue.counterName))
                        }
                    }
                }

                return result
            }
        }
    }

    /** @return the missing reference if the condition can't be found in the action event, null if it is found. */
    private suspend fun getMissingConditionReference(
        copyResultEvents: Map<Identifier, Event>,
        eventId: Identifier,
        conditionId: Identifier,
    ): MissingCopyReference.ScreenConditionReference? {
        val isFound = copyResultEvents[eventId]?.conditions?.any { it.id == conditionId } == true
        if (isFound) return null

        // The referenced condition can belong to another edited event not yet saved in database
        val name = copyResultEvents.values
            .firstNotNullOfOrNull { event -> event.conditions.find { it.id == conditionId }?.name }
            ?: smartRepository.getConditionName(conditionId)
            ?: "Unknown"

        return MissingCopyReference.ScreenConditionReference(name = name, conditionId = conditionId)
    }

    private fun Notification.getMissingReferences(): List<MissingCopyReference> =
        messageText.findCounterReferences()
            .filter { counterName -> editionRepository.editionState.getCounter(counterName) == null }
            .map { counterName -> MissingCopyReference.CounterReference(counterName) }

    private fun SetText.getMissingReferences(): List<MissingCopyReference> =
        text.findCounterReferences()
            .filter { counterName -> editionRepository.editionState.getCounter(counterName) == null }
            .map { counterName -> MissingCopyReference.CounterReference(counterName) }

    private suspend fun ToggleEvent.getMissingReferences(copyResultEvents: Map<Identifier, Event>): List<MissingCopyReference> {
        if (toggleAll) return emptyList()

        // We don't want one error per toggle, as if one is valid, all them of will most likely be
        // Just take the first one found, UI forces an update in batches anyway
        val invalidToggle = eventToggles.find { toggle ->
            toggle.toggleTargetId?.let { toggleTargetId ->
                !copyResultEvents.contains(toggleTargetId)
            } ?: false
        } ?: return emptyList()

        val name = invalidToggle.toggleTargetId
            ?.let { eventId -> smartRepository.getEventName(eventId) }
            ?: "Unknown"

        return listOf(MissingCopyReference.EventToggleReference(name))
    }
}
