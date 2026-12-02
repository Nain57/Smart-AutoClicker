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
@file:OptIn(ExperimentalCoroutinesApi::class)

package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain

import android.util.Log

import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.ScenarioEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class EditionRepository @Inject constructor(
    private val repository: SmartRepository,
    private val bitmapRepository: BitmapRepository,
    displayConfigManager: DisplayConfigManager,
    thirdPartyRepository: ThirdPartyRepository,
) {

    /** Keep tracks of all changes in the currently edited scenario. */
    private val scenarioEditor: ScenarioEditor = ScenarioEditor()

    /** Provides creators for all elements in an edited scenario. */
    val editedItemsBuilder: EditedItemsBuilder =
        EditedItemsBuilder(displayConfigManager, bitmapRepository, thirdPartyRepository, scenarioEditor)

    /** Provides the states of all elements in the edited scenario. */
    val editionState: IEditionState = EditionState(scenarioEditor)

    /** Tells if the editions made on the scenario are synchronized with the database values. */
    val isEditionSynchronized: Flow<Boolean> = scenarioEditor.editedScenario
        .map { it == null }
    /** Tells if the user is currently editing a scenario. */
    val isEditingScenario: Flow<Boolean> = scenarioEditor.editedScenario
        .map { it?.id != null }
    /** @return true if a scenario edition is in progress. */
    fun isEditionRunning(): Boolean =
        scenarioEditor.editedScenario.value != null

    /** Tells if the user is currently editing an event group. */
    val isEditingEventGroup: Flow<Boolean> = scenarioEditor.editedEventGroup
        .map { it?.id != null }
    /** Tells if the user is currently editing an event. */
    val isEditingEvent: Flow<Boolean> = scenarioEditor.currentEventEditor
        .flatMapLatest { eventsEditor -> eventsEditor?.editedItem ?: flowOf(null) }
        .map { it?.id != null }
    /** Tells if the user is currently editing a condition. */
    val isEditingCondition: Flow<Boolean> = scenarioEditor.currentEventEditor
        .flatMapLatest { eventsEditor -> eventsEditor?.conditionsEditor?.editedItem ?: flowOf(null) }
        .map { it?.id != null }
    /** Tells if the user is currently editing an action. */
    val isEditingAction: Flow<Boolean> = scenarioEditor.currentEventEditor
        .flatMapLatest { eventsEditor -> eventsEditor?.actionsEditor?.editedItem ?: flowOf(null) }
        .map { it?.id != null }
    /** Tells if the user is currently editing an Intent Extra. */
    val isEditingIntentExtra: Flow<Boolean> = scenarioEditor.currentEventEditor
        .flatMapLatest { eventsEditor -> eventsEditor?.actionsEditor?.intentExtraEditor?.editedItem ?: flowOf(null) }
        .map { it?.id != null }

    // --- SCENARIO

    /** Set the scenario to be configured. */
    suspend fun startEdition(scenarioId: Long): Boolean {
        val scenario = repository.getScenario(scenarioId) ?: run {
            Log.e(TAG, "Can't start edition, scenario $scenarioId not found")
            return false
        }

        Log.d(TAG, "Start edition of scenario $scenarioId")

        scenarioEditor.startEdition(
            scenario = scenario,
            eventGroups = repository.getEventGroups(scenarioId),
            counters = repository.getCounters(scenarioId),
        )
        return true
    }

    /** Save editions changes in the database. */
    suspend fun saveEditions(): Boolean {
        Log.d(TAG, "Save editions")

        val updateResult = repository.updateScenario(
            scenario = scenarioEditor.editedScenario.value ?: return false,
            eventGroups = scenarioEditor.getAllEditedEventGroups(),
            counters = scenarioEditor.allEditedCounters.value ?: emptyList(),
        )

        // In case of error, do not stop the edition
        if (!updateResult) return false

        scenarioEditor.stopEdition()
        editedItemsBuilder.resetBuilder()

        return true
    }

    /** Cancel all changes made during the edition. */
    suspend fun stopEdition() {
        Log.d(TAG, "Stop edition")
        scenarioEditor.stopEdition()
        bitmapRepository.deleteImageConditionBitmaps(editedItemsBuilder.newImageConditionsPaths)
        editedItemsBuilder.resetBuilder()
    }

    /** Update the currently edited scenario. */
    fun updateEditedScenario(scenario: Scenario): Unit = scenarioEditor.updateEditedScenario(scenario)
    /** Update the priority of the event groups in the scenario. */
    fun updateEventGroupsOrder(newGroups: List<EventGroup>) {
        scenarioEditor.updateEventGroupsOrder(
            newGroups.mapIndexed { index, group -> group.copy(priority = index) }
        )
    }
    /** Update the priority of the events in a group. */
    fun updateGroupEventsOrder(groupId: Identifier, newEvents: List<Event>) {
        scenarioEditor.updateGroupEventsOrder(
            groupId = groupId,
            groupEvents = newEvents.mapIndexed { index, event -> event.copy(groupId = groupId, priority = index) },
        )
    }
    /** Move events to the end of another group. */
    fun moveEventsToGroup(eventIds: Set<Identifier>, groupId: Identifier) {
        scenarioEditor.moveEventsToGroup(eventIds, groupId)
    }

    fun addNewCounter(counter: Counter) {
        scenarioEditor.addCounter(counter)
    }

    fun updateCounter(counter: Counter) {
        scenarioEditor.updateCounter(counter)
    }

    fun deleteCounter(counter: Counter) {
        scenarioEditor.deleteCounter(counter)
    }

    // --- EVENT GROUP

    fun startEventGroupEdition(group: EventGroup) =
        scenarioEditor.startEventGroupEdition(group)
    fun updateEditedEventGroup(group: EventGroup) =
        scenarioEditor.updateEditedEventGroup(group)
    fun upsertEditedEventGroup() =
        scenarioEditor.upsertEditedEventGroup()
    fun deleteEditedEventGroup() =
        scenarioEditor.deleteEditedEventGroup()
    fun stopEventGroupEdition() =
        scenarioEditor.stopEventGroupEdition()


    // --- EVENT

    fun startEventEdition(event: Event) =
        scenarioEditor.startEventEdition(event)
    fun updateEditedEvent(event: Event) =
        scenarioEditor.updateEditedEvent(event)
    fun updateActionsOrder(actions: List<Action>) {
        scenarioEditor.updateActionsOrder(
            actions.mapIndexed { index, action -> action.copyBase(priority = index) }
        )
    }
    fun updateConditionsOrder(conditions: List<Condition>) {
        scenarioEditor.updateConditionsOrder(
            conditions.mapIndexed { index, condition -> condition.copyWithPriority(priority = index) }
        )
    }

    /** Update the conditions of the edited event without changing their order, such as their links. */
    fun updateEditedEventConditions(conditions: List<Condition>) {
        scenarioEditor.updateConditions(conditions)
    }

    /** Replace the conditions and the actions of the edited event, such as to restore a previous state. */
    fun restoreEditedEventChildren(conditions: List<Condition>, actions: List<Action>) {
        scenarioEditor.setEditedEventChildren(conditions, actions)
    }

    fun upsertEditedEvent() =
        scenarioEditor.upsertEditedEvent()
    fun deleteEditedEvent() =
        scenarioEditor.deleteEditedEvent()
    fun stopEventEdition(): Unit =
        scenarioEditor.stopEventEdition()


    // --- CONDITION

    fun startConditionEdition(condition: Condition) =
        scenarioEditor.currentEventEditor.value?.conditionsEditor?.startItemEdition(condition)
    /** Start the edition of [condition], inserted at [insertionIndex] in the event conditions if it is a new one. */
    fun startConditionEdition(condition: Condition, insertionIndex: Int) =
        scenarioEditor.currentEventEditor.value?.conditionsEditor?.startItemEdition(condition, insertionIndex)
    fun updateEditedCondition(condition: Condition) =
        scenarioEditor.currentEventEditor.value?.conditionsEditor?.updateEditedItem(condition)
    fun upsertEditedCondition() =
        scenarioEditor.currentEventEditor.value?.conditionsEditor?.upsertEditedItem()
    fun deleteEditedCondition() =
        scenarioEditor.currentEventEditor.value?.conditionsEditor?.deleteEditedItem()
    fun stopConditionEdition() =
        scenarioEditor.currentEventEditor.value?.conditionsEditor?.stopItemEdition()


    // --- ACTION

    fun startActionEdition(action: Action) =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.startItemEdition(action)
    /** Start the edition of [action], inserted at [insertionIndex] in the event actions if it is a new one. */
    fun startActionEdition(action: Action, insertionIndex: Int) =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.startItemEdition(action, insertionIndex)
    fun updateEditedAction(action: Action) =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.updateEditedItem(action)
    fun upsertEditedAction() =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.upsertEditedItem()
    fun deleteEditedAction() =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.deleteEditedItem()
    fun stopActionEdition() =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.stopItemEdition()


    // --- INTENT EXTRA

    /** Replace the edited intent with another version of it, including its extras. */
    fun updateEditedIntentAndExtras(intent: Intent) {
        val actionsEditor = scenarioEditor.currentEventEditor.value?.actionsEditor ?: return
        actionsEditor.intentExtraEditor.updateList(intent.extras.orEmpty())
        // After the extras, as updating their list also updates the edited action
        actionsEditor.updateEditedItem(intent)
    }

    fun startIntentExtraEdition(extra: IntentExtra<out Any>) =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.intentExtraEditor?.startItemEdition(extra)
    fun updateEditedIntentExtra(extra: IntentExtra<out Any>) =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.intentExtraEditor?.updateEditedItem(extra)
    fun upsertEditedIntentExtra() =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.intentExtraEditor?.upsertEditedItem()
    fun deleteEditedIntentExtra() =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.intentExtraEditor?.deleteEditedItem()
    fun stopIntentExtraEdition() =
        scenarioEditor.currentEventEditor.value?.actionsEditor?.intentExtraEditor?.stopItemEdition()
}


/** Tag for logs */
private const val TAG = "EditionRepository"

/** Priorities are normalized in place by the editors: copy first to keep the reference list untouched. */
private fun Condition.copyWithPriority(priority: Int): Condition =
    when (this) {
        is ScreenCondition -> copyCondition(priority = priority)
        is TriggerCondition.OnBroadcastReceived -> copy(priority = priority)
        is TriggerCondition.OnCounterCountReached -> copy(priority = priority)
        is TriggerCondition.OnTimerReached -> copy(priority = priority)
    }