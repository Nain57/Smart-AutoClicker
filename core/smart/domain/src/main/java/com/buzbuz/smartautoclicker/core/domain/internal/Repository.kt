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
package com.buzbuz.smartautoclicker.core.domain.internal

import android.util.Log
import com.buzbuz.smartautoclicker.core.base.FILE_EXTENSION_PNG

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.ScenarioDataSource
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.domain.model.scenario.ScenarioContent

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Repository for the database and bitmap manager.
 * Provide the access to the scenario, events, actions and conditions from the database and the conditions bitmap from
 * the application data folder.
 */
internal class Repository @Inject internal constructor(
    private val dataSource: ScenarioDataSource,
    private val bitmapRepository: BitmapRepository,
): SmartRepository {

    override val scenarios: Flow<List<Scenario>>
        get() = dataSource.scenarios()

    override val allEvents: Flow<List<Event>>
        get() = dataSource.allEvents()

    override val allEventGroups: Flow<List<EventGroup>>
        get() = dataSource.allEventGroups()

    override val allConditions: Flow<List<Condition>>
        get() = dataSource.getAllConditions()

    override val allActions: Flow<List<Action>>
        get() = dataSource.getAllActions()

    override val eventsCount: Flow<Int>
        get() = dataSource.eventsCount()

    override val conditionsCount: Flow<Int>
        get() = dataSource.conditionsCount()

    override val actionsCount: Flow<Int>
        get() = dataSource.actionsCount()

    override val legacyConditionsCount: Flow<Int>
        get() = dataSource.getLegacyImageConditionsFlow()
            .map { it.size }
            .distinctUntilChanged()


    override suspend fun getScenario(scenarioId: Long): Scenario? =
        dataSource.getScenario(scenarioId)

    override fun getScenarioFlow(scenarioId: Long): Flow<Scenario?> =
        dataSource.getScenarioFlow(scenarioId)

    override suspend fun getEvents(scenarioId: Long): List<Event> =
        dataSource.getEvents(scenarioId)

    override fun getEventsFlow(scenarioId: Long): Flow<List<Event>> =
        dataSource.getEventsFlow(scenarioId)

    override suspend fun getEventGroups(scenarioId: Long): List<EventGroup> =
        dataSource.getEventGroups(scenarioId)

    override fun getEventGroupsFlow(scenarioId: Long): Flow<List<EventGroup>> =
        dataSource.getEventGroupsFlow(scenarioId)

    override fun getCountersFlow(scenarioId: Long): Flow<List<Counter>> =
        dataSource.getCountersFlow(scenarioId)

    override suspend fun getCounters(scenarioId: Long): List<Counter> =
        dataSource.getCounters(scenarioId)

    override suspend fun getConditionName(conditionId: Identifier): String? =
        dataSource.getConditionName(conditionId.databaseId)

    override suspend fun getEventName(eventId: Identifier): String? =
        dataSource.getEventName(eventId.databaseId)

    override suspend fun getEventGroupName(groupId: Identifier): String? =
        dataSource.getEventGroupName(groupId.databaseId)

    override suspend fun addScenario(scenario: Scenario): Long =
        dataSource.addScenario(scenario)

    override suspend fun deleteScenario(scenarioId: Identifier): Unit =
        dataSource.deleteScenario(scenarioId, ::clearRemovedConditionsBitmaps)

    override suspend fun markAsUsed(scenarioId: Identifier) {
        dataSource.markAsUsed(scenarioId.databaseId)
    }

    override suspend fun addScenarioCopy(content: ScenarioContent): Long? =
        dataSource.addCompleteScenario(content, ::clearRemovedConditionsBitmaps)

    override suspend fun addScenarioCopy(scenarioId: Long, copyName: String): Boolean {
        val content = dataSource.getScenarioContentCopy(scenarioId) ?: return false

        return dataSource.addCompleteScenario(
            content.copy(scenario = content.scenario.copy(name = copyName)),
            ::clearRemovedConditionsBitmaps,
        ) != null
    }

    override suspend fun updateScenario(scenario: Scenario, eventGroups: List<EventGroup>, counters: List<Counter>): Boolean =
        dataSource.updateScenario(scenario, eventGroups, counters, ::clearRemovedConditionsBitmaps)

    override suspend fun renameScenario(scenarioId: Long, name: String): Unit =
        dataSource.renameScenario(scenarioId, name)

    override suspend fun migrateLegacyImageConditions(): Boolean {
        val legacyConditions = dataSource.getLegacyImageConditions()
        Log.i(TAG, "Migrating ${legacyConditions.size} image conditions...")

        var success = true
        val removedPaths = mutableMapOf<String, String>()

        legacyConditions.forEach { condition ->
            val oldPath = condition.path
            if (oldPath.endsWith(FILE_EXTENSION_PNG)) return@forEach

            val newPath =
                if (removedPaths.containsKey(oldPath)) removedPaths[oldPath]
                else bitmapRepository.migrateImageConditionBitmap(
                    path = oldPath,
                    width = condition.width,
                    height = condition.height,
                )

            if (newPath == null) {
                success = false
                Log.w(TAG, "Can't migrate legacy condition ${condition.id}:${condition.name}")
                return@forEach
            }

            removedPaths[oldPath] = newPath
            dataSource.updateLegacyImageConditionPath(
                conditionId = condition.id,
                newPath = newPath,
            )
        }

        return success
    }

    /**
     * Remove bitmaps from the application data folder.
     * @param removedPath the list of path for the bitmaps to be removed.
     */
    private suspend fun clearRemovedConditionsBitmaps(removedPath: List<String>) {
        Log.d(TAG, "Clearing removed conditions bitmaps: $removedPath")
        val deletedPaths = removedPath.filter { path ->
            path.isNotEmpty() && dataSource.getImageConditionPathUsageCount(path) == 0
        }

        Log.d(TAG, "Removed conditions count: ${removedPath.size}; Unused bitmaps after removal: ${deletedPaths.size}")
        if (deletedPaths.isNotEmpty()) bitmapRepository.deleteImageConditionBitmaps(deletedPaths)
    }
}

/** Tag for logs. */
private const val TAG = "RepositoryImpl"
