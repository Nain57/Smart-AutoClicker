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
package com.buzbuz.smartautoclicker.core.database.datasource

import android.util.Log
import androidx.room.withTransaction

import com.buzbuz.smartautoclicker.core.base.DatabaseListUpdater
import com.buzbuz.smartautoclicker.core.base.extensions.mapList
import com.buzbuz.smartautoclicker.core.base.identifier.DATABASE_ID_INSERTION
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.base.interfaces.areComplete
import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.database.entity.ActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventToggleEntity
import com.buzbuz.smartautoclicker.core.database.entity.IntentExtraEntity
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioStatsEntity
import com.buzbuz.smartautoclicker.core.domain.model.legacy.LegacyImageCondition
import com.buzbuz.smartautoclicker.core.domain.ScenarioDataSource
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.database.mapper.toFingerEntity
import com.buzbuz.smartautoclicker.core.database.mapper.toDomain
import com.buzbuz.smartautoclicker.core.database.mapper.toDomainEvent
import com.buzbuz.smartautoclicker.core.database.mapper.toMotionEntity
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.database.mapper.toEntity
import com.buzbuz.smartautoclicker.core.database.mapper.toGestureFingerEntity
import com.buzbuz.smartautoclicker.core.database.mapper.toGestureMotionEntities
import com.buzbuz.smartautoclicker.core.database.mapper.targetedConditionId
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Positionable
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.domain.model.scenario.ScenarioContent
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

import java.lang.Exception
import javax.inject.Inject
import javax.inject.Singleton

import kotlin.math.max

@Singleton
internal class RoomScenarioDataSource @Inject constructor(
    private val database: ClickDatabase,
) : ScenarioDataSource {

    /** State of scenario during an update, to keep track of ids mapping. */
    private val scenarioUpdateState = ScenarioUpdateState()

    override fun scenarios(): Flow<List<Scenario>> =
        database.scenarioDao().getScenariosWithEvents().mapList { it.toDomain() }

    override fun allEvents(): Flow<List<Event>> =
        database.eventDao().getAllEventsFlow().mapList { it.toDomainEvent() }

    override fun allEventGroups(): Flow<List<EventGroup>> =
        database.eventGroupDao().getAllCompleteEventGroupsFlow().mapList { it.toDomain() }

    override fun getAllConditions(): Flow<List<Condition>> =
        database.conditionDao().getAllConditions().mapList { it.toDomain() }

    override fun getAllActions(): Flow<List<Action>> =
        database.actionDao().getAllActions().mapList { it.toDomain() }

    override fun eventsCount(): Flow<Int> =
        database.eventDao().getEventsCount()

    override fun conditionsCount(): Flow<Int> =
        database.conditionDao().getConditionsCount()

    override fun actionsCount(): Flow<Int> =
        database.actionDao().getActionsCount()

    override suspend fun getScenario(scenarioId: Long): Scenario? =
        database.scenarioDao().getScenario(scenarioId)?.toDomain()

    override fun getScenarioFlow(scenarioId: Long): Flow<Scenario?> =
        database.scenarioDao().getScenarioFlow(scenarioId).map { it?.toDomain() }

    override suspend fun getScenarioContentCopy(scenarioId: Long): ScenarioContent? =
        database.scenarioDao().getCompleteScenario(scenarioId)?.toDomain(cleanIds = true)

    override suspend fun getEvents(scenarioId: Long): List<Event> =
        database.eventDao().getCompleteEvents(scenarioId).map { it.toDomainEvent() }

    override fun getEventsFlow(scenarioId: Long): Flow<List<Event>> =
        database.eventDao().getCompleteEventsFlow(scenarioId).mapList { it.toDomainEvent() }

    override suspend fun getEventGroups(scenarioId: Long): List<EventGroup> =
        database.eventGroupDao().getCompleteEventGroups(scenarioId).map { it.toDomain() }

    override fun getEventGroupsFlow(scenarioId: Long): Flow<List<EventGroup>> =
        database.eventGroupDao().getCompleteEventGroupsFlow(scenarioId).mapList { it.toDomain() }

    override suspend fun getCounters(scenarioId: Long): List<Counter> =
        database.countersDao().getScenarioCounters(scenarioId).map { it.toDomain() }

    override fun getCountersFlow(scenarioId: Long): Flow<List<Counter>> =
        database.countersDao().getScenarioCountersFlow(scenarioId).mapList { it.toDomain() }

    override suspend fun getImageConditionPathUsageCount(path: String): Int =
        database.conditionDao().getValidPathCount(path)

    override suspend fun getConditionName(conditionId: Long): String? =
        database.conditionDao().getConditionName(conditionId)

    override suspend fun getEventName(eventId: Long): String? =
        database.eventDao().getEventName(eventId)

    override suspend fun getEventGroupName(groupId: Long): String? =
        database.eventGroupDao().getEventGroupName(groupId)

    override suspend fun addScenario(scenario: Scenario): Long {
        Log.d(TAG, "Add scenario to the database: ${scenario.id}")
        return database.scenarioDao().add(scenario.toEntity())
    }

    override suspend fun deleteScenario(scenarioId: Identifier, onImageConditionsRemoved: suspend (List<String>) -> Unit) {
        Log.d(TAG, "Delete scenario from the database: $scenarioId")

        val removedConditionsPath = mutableListOf<String>()
        database.eventDao().getEventsIds(scenarioId.databaseId).forEach { eventId ->
            database.conditionDao().getConditionsPaths(eventId).forEach { path ->
                if (!removedConditionsPath.contains(path)) removedConditionsPath.add(path)
            }
        }

        database.scenarioDao().delete(scenarioId.databaseId)
        onImageConditionsRemoved(removedConditionsPath)
    }

    override suspend fun addCompleteScenario(
        content: ScenarioContent,
        onImageConditionsRemoved: suspend (List<String>) -> Unit,
    ): Long? {
        val (scenario, eventGroups, counters) = content
        Log.d(TAG, "Add scenario copy to the database: ${scenario.id}")

        // Check the event groups correctness
        if (!eventGroups.areComplete())
            throw IllegalArgumentException("Can't update scenario content, one of the event group is not complete")

        return try {
            var scenarioId: Identifier? = null
            val conditionsRemoved = mutableListOf<String>()
            database.withTransaction {
                // First insert the scenario to get its database id, and put it in all event groups
                scenarioId = Identifier(
                    databaseId = database.scenarioDao().add(scenario.toEntity())
                )

                updateEventGroups(
                    scenarioDbId = scenarioId.databaseId,
                    eventGroups = eventGroups,
                    onImageConditionsRemoved = { removed -> conditionsRemoved += removed },
                )

                updateCounters(
                    scenarioDbId = scenarioId.databaseId,
                    newCounters = counters,
                )
            }

            onImageConditionsRemoved(conditionsRemoved)
            scenarioId?.databaseId
        } catch (ex: Exception) {
            Log.e(TAG, "Error while inserting scenario copy", ex)
            null
        }
    }

    override suspend fun updateScenario(
        scenario: Scenario,
        eventGroups: List<EventGroup>,
        counters: List<Counter>,
        onImageConditionsRemoved: suspend (List<String>) -> Unit,
    ): Boolean {
        Log.d(TAG, "Update scenario in the database: ${scenario.id}")

        return try {
            val conditionsRemoved = mutableListOf<String>()
            database.withTransaction {
                // Update scenario entity values
                database.scenarioDao().update(scenario.toEntity())
                // Update scenario content
                updateEventGroups(
                    scenarioDbId = scenario.id.databaseId,
                    eventGroups = eventGroups,
                    onImageConditionsRemoved = { removed -> conditionsRemoved += removed },
                )
                // Update counters
                updateCounters(
                    scenarioDbId = scenario.id.databaseId,
                    newCounters = counters,
                )
            }

            onImageConditionsRemoved(conditionsRemoved)
            true
        } catch (ex: Exception) {
            Log.e(TAG, "Error while updating scenario\n* Scenario=$scenario\n* EventGroups=$eventGroups\n", ex)
            false
        }
    }

    override suspend fun renameScenario(scenarioId: Long, name: String) {
        Log.d(TAG, "Rename scenario in the database: $scenarioId")
        database.scenarioDao().updateName(scenarioId, name)
    }

    override suspend fun markAsUsed(scenarioDbId: Long) {
        database.scenarioDao().let { scenarioDao ->
            val previousStats = scenarioDao.getScenarioStats(scenarioDbId)
            if (previousStats != null) {
                scenarioDao.updateScenarioStats(
                    previousStats.copy(
                        lastStartTimestampMs = System.currentTimeMillis(),
                        startCount = previousStats.startCount + 1,
                    )
                )
            } else {
                scenarioDao.addScenarioStats(
                    ScenarioStatsEntity(
                        id = DATABASE_ID_INSERTION,
                        scenarioId = scenarioDbId,
                        lastStartTimestampMs = System.currentTimeMillis(),
                        startCount = 1,
                    )
                )
            }
        }
    }

    override suspend fun getLegacyImageConditions(): List<LegacyImageCondition> =
        database.conditionDao().getLegacyImageConditions().mapNotNull { it.toLegacyImageCondition() }

    override fun getLegacyImageConditionsFlow(): Flow<List<LegacyImageCondition>> = flow {
        emitAll(
            database.conditionDao().getLegacyImageConditionsFlow()
                .map { conditions -> conditions.mapNotNull { it.toLegacyImageCondition() } }
        )
    }

    override suspend fun updateLegacyImageConditionPath(conditionId: Long, newPath: String) {
        val condition = database.conditionDao().getLegacyImageConditions().find { it.id == conditionId } ?: return
        database.conditionDao().updateCondition(condition.copy(path = newPath))
    }

    /**
     * Update the event groups of a scenario, and all of their events.
     *
     * Groups are added and updated before the events, as the events need the database id of their group. Removed
     * groups are deleted only once the events are updated, as their deletion cascades to the events they still
     * contain in database: an event moved from a removed group to another one must be moved before.
     */
    private suspend fun updateEventGroups(
        scenarioDbId: Long,
        eventGroups: List<EventGroup>,
        onImageConditionsRemoved: suspend (List<String>) -> Unit,
    ) {
        scenarioUpdateState.initUpdateState()
        val updater = DatabaseListUpdater<EventGroup, EventGroupEntity>()

        Log.d(TAG, "Updating event groups in the database for scenario $scenarioDbId")
        updater.refreshUpdateValues(
            currentEntities = database.eventGroupDao().getEventGroups(scenarioDbId),
            newItems = eventGroups,
            mappingClosure = { group -> group.toEntity(scenarioDbId = scenarioDbId) },
        )
        Log.d(TAG, "Event groups updater: $updater")

        val removedGroups = mutableListOf<EventGroupEntity>()
        database.eventGroupDao().let { eventGroupDao ->
            updater.executeUpdate(
                addList = eventGroupDao::addEventGroups,
                updateList = eventGroupDao::updateEventGroups,
                removeList = { removed -> removedGroups.addAll(removed) },
                onSuccess = { addedMapping, _, _, _ ->
                    addedMapping.forEach { (domainId, dbId) ->
                        scenarioUpdateState.addEventGroupIdMapping(domainId, dbId)
                    }
                }
            )
        }

        updateEvents(
            scenarioDbId = scenarioDbId,
            events = eventGroups.flatMap { group ->
                group.events.map { event -> event.copy(groupId = group.id) }
            },
            onImageConditionsRemoved = onImageConditionsRemoved,
        )

        if (removedGroups.isNotEmpty()) database.eventGroupDao().deleteEventGroups(removedGroups)
    }

    /**
     * Update all events of a scenario, whatever their group is.
     * Event groups must have been inserted in the database before calling this method.
     */
    private suspend fun updateEvents(
        scenarioDbId: Long,
        events: List<Event>,
        onImageConditionsRemoved: suspend (List<String>) -> Unit,
    ) {
        val updater = DatabaseListUpdater<Event, EventEntity>()

        Log.d(TAG, "Updating events in the database for scenario $scenarioDbId")
        updater.refreshUpdateValues(
            currentEntities = database.eventDao().getEvents(scenarioDbId),
            newItems = events,
            mappingClosure = { event ->
                event.toEntity(groupDbId = scenarioUpdateState.getEventGroupDbId(event.groupId))
            }
        )
        Log.d(TAG, "Events updater: $updater")

        database.eventDao().let { eventDao ->
            updater.executeUpdate(
                addList = eventDao::addEvents,
                updateList = eventDao::updateEvent,
                removeList = { removed ->
                    // Conditions are deleted by cascade with their event, get their paths before
                    if (removed.isNotEmpty()) onImageConditionsRemoved(getImageConditionsPaths(removed))
                    eventDao.deleteEvents(removed)
                },
                onSuccess = { addedMapping, added, updated, _ ->
                    addedMapping.forEach { (domainId, dbId) ->
                        scenarioUpdateState.addEventIdMapping(domainId, dbId)
                    }

                    updateEventsChildren(
                        events = buildList {
                            addAll(added)
                            addAll(updated)
                        },
                        onImageConditionsRemoved = onImageConditionsRemoved,
                    )
                }
            )
        }
    }

    private suspend fun getImageConditionsPaths(events: List<EventEntity>): List<String> =
        events
            .flatMap { event -> database.conditionDao().getConditionsPaths(event.id) }
            .distinct()

    private suspend fun updateEventsChildren(
        events: List<Event>,
        onImageConditionsRemoved: suspend (List<String>) -> Unit,
    ) {
        // Actions can reference a condition, do them all first
        events.forEach { event ->
            updateConditions(
                eventDbId = scenarioUpdateState.getEventDbId(event.id),
                newConditions = event.conditions,
                onImageConditionsRemoved = onImageConditionsRemoved,
            )
        }

        // Second iteration for actions
        events.forEach { event ->
            updateActions(
                eventDbId = scenarioUpdateState.getEventDbId(event.id),
                newActions = event.actions,
            )
        }
    }

    private suspend fun updateConditions(
        eventDbId: Long,
        newConditions: List<Condition>,
        onImageConditionsRemoved: suspend (List<String>) -> Unit,
    ) {
        val updater = DatabaseListUpdater<Condition, ConditionEntity>()

        Log.d(TAG, "Updating conditions in the database for event $eventDbId")
        updater.refreshUpdateValues(
            currentEntities = database.conditionDao().getConditions(eventDbId),
            newItems = newConditions,
            mappingClosure = { condition ->
                condition.copyWithNewId(evtId = Identifier(databaseId = eventDbId)).toEntity()
            }
        )
        Log.d(TAG, "Conditions updater: $updater")

        database.conditionDao().let { conditionDao ->
            updater.executeUpdate(
                addList = conditionDao::addConditions,
                updateList = conditionDao::updateConditions,
                removeList = conditionDao::deleteConditions,
                onSuccess = { addedMapping, _, _, removed ->
                    addedMapping.forEach { (domainId, dbId) ->
                        scenarioUpdateState.addConditionIdMapping(domainId, dbId)
                    }

                    if (removed.isNotEmpty()) onImageConditionsRemoved(removed.mapNotNull { it.path })
                }
            )
        }
    }

    private suspend fun updateActions(eventDbId: Long, newActions: List<Action>) {
        val currentCompleteActions = database.actionDao().getCompleteActions(eventDbId)
        val currentActionsEntities = currentCompleteActions.map { it.action }
        val updater = DatabaseListUpdater<Action, ActionEntity>()

        Log.d(TAG, "Updating actions in the database for event $eventDbId")
        updater.refreshUpdateValues(
            currentEntities = currentActionsEntities,
            newItems = newActions,
            mappingClosure = { actionInEvent ->
                actionInEvent.toEntity().apply {
                    eventId = eventDbId
                    counterOperationConditionId = actionInEvent.getCounterOperationConditionIdentifier()
                        ?.let(scenarioUpdateState::getConditionDbId)
                }
            }
        )
        Log.d(TAG, "Actions updater: $updater")

        database.actionDao().let { actionDao ->
            updater.executeUpdate(
                addList = actionDao::addActions,
                updateList = actionDao::updateActions,
                removeList = actionDao::deleteActions,
                onSuccess = { addedMapping, added, updated, _ ->
                    addedMapping.forEach { (domainId, dbId) ->
                        scenarioUpdateState.addActionIdMapping(domainId, dbId)
                    }

                    updateActionsChildren(buildList {
                        addAll(added)
                        addAll(updated)
                    })
                }
            )
        }
    }

    private suspend fun updateActionsChildren(actions: List<Action>) {
        actions.forEach { action ->
            when (action) {
                is Click -> {
                    updateClickGesture(
                        actionDbId = scenarioUpdateState.getActionDbId(action.id),
                        click = action,
                    )
                }

                is Gesture -> {
                    updateGestureFingers(
                        actionDbId = scenarioUpdateState.getActionDbId(action.id),
                        newFingers = action.fingers,
                    )
                }

                is Intent -> {
                    action.extras?.let { extras ->
                        updateIntentExtras(
                            actionDbId = scenarioUpdateState.getActionDbId(action.id),
                            newExtras = extras,
                        )
                    }
                }

                is ToggleEvent -> {
                    updateEventToggles(
                        actionDbId = scenarioUpdateState.getActionDbId(action.id),
                        newToggles = action.eventToggles,
                    )
                }

                else -> Unit
            }
        }
    }

    private suspend fun updateClickGesture(actionDbId: Long, click: Click) {
        val dao = database.actionDao()
        dao.deleteFingersByActionId(actionDbId)

        val fingerDbId = dao.addFinger(click.toGestureFingerEntity(actionId = actionDbId))
        dao.addMotions(
            click.toGestureMotionEntities(
                fingerId = fingerDbId,
                clickOnConditionDbId = click.getClickOnConditionId()?.let(scenarioUpdateState::getConditionDbId),
            )
        )
    }

    private suspend fun updateGestureFingers(actionDbId: Long, newFingers: List<GestureFinger>) {
        val dao = database.actionDao()
        dao.deleteFingersByActionId(actionDbId)

        newFingers.forEachIndexed { fingerIndex, finger ->
            val fingerDbId = dao.addFinger(finger.toFingerEntity(actionId = actionDbId, index = fingerIndex))
            dao.addMotions(
                finger.motions.mapIndexed { motionIndex, motion ->
                    motion.toMotionEntity(fingerId = fingerDbId, index = motionIndex).apply {
                        conditionId = motion.getConditionIdentifier()?.let(scenarioUpdateState::getConditionDbId)
                    }
                }
            )
        }
    }

    private suspend fun updateIntentExtras(actionDbId: Long, newExtras: List<IntentExtra<out Any>>) {
        val updater = DatabaseListUpdater<IntentExtra<out Any>, IntentExtraEntity>()

        updater.refreshUpdateValues(
            currentEntities = database.actionDao().getIntentExtras(actionDbId),
            newItems = newExtras,
            mappingClosure = { item ->
                item.toEntity().apply {
                    actionId = actionDbId
                }
            }
        )
        Log.d(TAG, "IntentExtra updater $updater")

        database.actionDao().let { actionDao ->
            updater.executeUpdate(
                addList = actionDao::addIntentExtras,
                updateList = actionDao::updateIntentExtras,
                removeList = actionDao::deleteIntentExtras,
            )
        }
    }

    private suspend fun updateEventToggles(actionDbId: Long, newToggles: List<EventToggle>) {
        val updater = DatabaseListUpdater<EventToggle, EventToggleEntity>()

        updater.refreshUpdateValues(
            currentEntities = database.actionDao().getEventsToggles(actionDbId),
            newItems = newToggles,
            mappingClosure = { item ->
                item.toEntity().apply {
                    actionId = actionDbId
                    when (item.toggleTarget) {
                        ToggleTarget.EVENT ->
                            toggleEventId = scenarioUpdateState.getEventDbId(item.toggleTargetId)
                        ToggleTarget.EVENT_GROUP ->
                            toggleEventGroupId = scenarioUpdateState.getEventGroupDbId(item.toggleTargetId)
                    }
                }
            }
        )
        Log.d(TAG, "EventToggle updater $updater")

        database.actionDao().let { actionDao ->
            updater.executeUpdate(
                addList = actionDao::addEventToggles,
                updateList = actionDao::updateEventToggles,
                removeList = actionDao::deleteEventToggles,
            )
        }
    }

    private suspend fun updateCounters(scenarioDbId: Long, newCounters: List<Counter>) {
        val toBeRemoved = database.countersDao()
            .getScenarioCounters(scenarioDbId)
            .toMutableList()

        newCounters.forEach { counter ->
            // Discard all items added/updated from the to be removed list
            val oldIndex = toBeRemoved.indexOfFirst { oldCounter -> oldCounter.name == counter.counterName }
            if (oldIndex in toBeRemoved.indices) toBeRemoved.remove(toBeRemoved[oldIndex])

            database.countersDao().upsertCounter(
                counter.toEntity().copy(scenarioId = scenarioDbId)
            )
        }

        toBeRemoved.forEach { counter ->
            database.countersDao().deleteCounter(counter.name, scenarioDbId)
        }
    }
}

/** @return the identifier of the condition this motion is positioned on, if any. */
private fun GestureFingerMotion.getConditionIdentifier(): Identifier? =
    (this as? Positionable)?.position?.targetedConditionId()

/** @return the identifier of the condition this action uses as counter operation value, if any. */
private fun Action.getCounterOperationConditionIdentifier(): Identifier? =
    ((this as? ChangeCounter)?.operationValue as? CounterOperationValue.Condition)?.conditionId

private fun ConditionEntity.toLegacyImageCondition(): LegacyImageCondition? =
    path?.let { legacyPath ->
        LegacyImageCondition(
            id = id,
            name = name,
            path = legacyPath,
            width = max(0, (areaRight ?: 0) - (areaLeft ?: 0)),
            height = max(0, (areaBottom ?: 0) - (areaTop ?: 0)),
        )
    }

/** Tag for logs. */
private const val TAG = "RoomScenarioDataSource"