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
package com.buzbuz.smartautoclicker.core.database.mapper

import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventExecutionFlowType
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EventMapperTests {

    @Test
    fun event_toEntity() {
        assertEquals(
            EventTestsData.getNewEventEntity(),
            EventTestsData.getNewEvent().toEntity(),
        )
    }

    @Test
    fun event_toEntity_withGroupDbId() {
        assertEquals(
            EventTestsData.getNewEventEntity(groupId = 99L),
            EventTestsData.getNewEvent().toEntity(groupDbId = 99L),
        )
    }

    @Test
    fun event_toEntity_withCooldown() {
        assertEquals(
            EventTestsData.getNewEventEntity(cooldownMs = 1500L),
            EventTestsData.getNewEvent(cooldownMs = 1500L).toEntity(),
        )
    }

    @Test
    fun event_toEntity_executionFlow() {
        EventExecutionFlow.entries.forEach { executionFlow ->
            assertEquals(
                EventTestsData.getNewEventEntity(executionFlow = EventExecutionFlowType.valueOf(executionFlow.name)),
                EventTestsData.getNewEvent(executionFlow = executionFlow).toEntity(),
            )
        }
    }

    @Test
    fun event_toDomain() {
        val completeEvent = CompleteEventEntity(
            event = EventTestsData.getNewEventEntity(),
            actions = emptyList(),
            conditions = emptyList(),
        )

        assertEquals(
            EventTestsData.getNewEvent(),
            completeEvent.toDomainEvent(),
        )
    }

    @Test
    fun event_toDomain_complete() {
        val event = CompleteEventEntity(
            event = EventTestsData.getNewEventEntity(),
            actions = listOf(ActionTestsData.getNewPauseEntity(eventId = EventTestsData.EVENT_ID)),
            conditions = listOf(
                ConditionTestsData.getNewImageConditionEntity(eventId = EventTestsData.EVENT_ID),
                ConditionTestsData.getNewTimerReachedConditionEntity(id = 2L, eventId = EventTestsData.EVENT_ID),
            ),
        ).toDomainEvent()

        assertEquals(
            EventTestsData.getNewEvent(
                actions = listOf(ActionTestsData.getNewPause(eventId = EventTestsData.EVENT_ID)),
                conditions = listOf(
                    ConditionTestsData.getNewImageCondition(eventId = EventTestsData.EVENT_ID),
                    ConditionTestsData.getNewTimerReachedCondition(id = 2L, eventId = EventTestsData.EVENT_ID),
                ),
            ),
            event,
        )
    }

    @Test
    fun event_toDomain_withCooldown() {
        val completeEvent = CompleteEventEntity(
            event = EventTestsData.getNewEventEntity(cooldownMs = 1500L),
            actions = emptyList(),
            conditions = emptyList(),
        )

        assertEquals(
            EventTestsData.getNewEvent(cooldownMs = 1500L),
            completeEvent.toDomainEvent(),
        )
    }

    @Test
    fun event_toDomain_executionFlow() {
        EventExecutionFlowType.entries.forEach { executionFlow ->
            val completeEvent = CompleteEventEntity(
                event = EventTestsData.getNewEventEntity(executionFlow = executionFlow),
                actions = emptyList(),
                conditions = emptyList(),
            )

            assertEquals(
                EventTestsData.getNewEvent(executionFlow = EventExecutionFlow.valueOf(executionFlow.name)),
                completeEvent.toDomainEvent(),
            )
        }
    }

    @Test
    fun event_toDomain_nullCooldown_defaultValue() {
        val completeEvent = CompleteEventEntity(
            event = EventTestsData.getNewEventEntity().copy(detectionCooldownMs = null),
            actions = emptyList(),
            conditions = emptyList(),
        )

        assertEquals(
            EventTestsData.getNewEvent(cooldownMs = 0L),
            completeEvent.toDomainEvent(),
        )
    }

    @Test
    fun event_toDomain_cleanIds() {
        val completeEvent = CompleteEventEntity(
            event = EventTestsData.getNewEventEntity(),
            actions = emptyList(),
            conditions = emptyList(),
        )

        assertEquals(
            EventTestsData.getNewEvent().copy(
                id = Identifier(id = EventTestsData.EVENT_ID, asTemporary = true),
                groupId = Identifier(id = EventTestsData.EVENT_GROUP_ID, asTemporary = true),
            ),
            completeEvent.toDomainEvent(cleanIds = true),
        )
    }

    @Test
    fun eventGroup_toEntity() {
        assertEquals(
            EventTestsData.getNewEventGroupEntity(priority = 3, enabledOnStart = false),
            EventTestsData.getNewEventGroup(priority = 3, enabledOnStart = false).toEntity(),
        )
    }

    @Test
    fun eventGroup_toEntity_withScenarioDbId() {
        assertEquals(
            EventTestsData.getNewEventGroupEntity(scenarioId = 99L),
            EventTestsData.getNewEventGroup().toEntity(scenarioDbId = 99L),
        )
    }

    @Test
    fun eventGroup_toDomain_eventsSortedByPriority() {
        val completeGroup = CompleteEventGroupEntity(
            group = EventTestsData.getNewEventGroupEntity(priority = 2),
            events = listOf(
                CompleteEventEntity(EventTestsData.getNewEventEntity(id = 1L, priority = 1), emptyList(), emptyList()),
                CompleteEventEntity(EventTestsData.getNewEventEntity(id = 2L, priority = 0), emptyList(), emptyList()),
            ),
        )

        assertEquals(
            EventTestsData.getNewEventGroup(
                priority = 2,
                events = listOf(
                    EventTestsData.getNewEvent(id = 2L, priority = 0),
                    EventTestsData.getNewEvent(id = 1L, priority = 1),
                ),
            ),
            completeGroup.toDomain(),
        )
    }

    @Test
    fun eventGroup_toDomain_cleanIds() {
        val completeGroup = CompleteEventGroupEntity(
            group = EventTestsData.getNewEventGroupEntity(),
            events = listOf(CompleteEventEntity(EventTestsData.getNewEventEntity(), emptyList(), emptyList())),
        )

        val group = completeGroup.toDomain(cleanIds = true)

        assertEquals(Identifier(id = EventTestsData.EVENT_GROUP_ID, asTemporary = true), group.id)
        assertEquals(Identifier(id = EventTestsData.EVENT_GROUP_SCENARIO_ID, asTemporary = true), group.scenarioId)
        assertEquals(Identifier(id = EventTestsData.EVENT_GROUP_ID, asTemporary = true), group.events.single().groupId)
    }
}
