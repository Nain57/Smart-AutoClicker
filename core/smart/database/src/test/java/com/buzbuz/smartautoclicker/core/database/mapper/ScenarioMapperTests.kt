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

import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupWithEvents
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioWithEvents
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroupSummary

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ScenarioMapperTests {

    @Test
    fun toEntity() {
        assertEquals(
            ScenarioTestsData.getNewScenarioEntity(),
            ScenarioTestsData.getNewScenario().toEntity()
        )
    }

    @Test
    fun toDomain_from_ScenarioWithEvents() {
        val scenarioWithEvents = ScenarioWithEvents(
            ScenarioTestsData.getNewScenarioEntity(),
            listOf(
                EventGroupWithEvents(
                    group = EventTestsData.getNewEventGroupEntity(id = 1L, name = "Last", priority = 1),
                    events = listOf(EventTestsData.getNewEventEntity(id = 1L, groupId = 1L)),
                ),
                EventGroupWithEvents(
                    group = EventTestsData.getNewEventGroupEntity(id = 2L, name = "First", priority = 0),
                    events = listOf(
                        EventTestsData.getNewEventEntity(id = 2L, groupId = 2L),
                        EventTestsData.getNewEventEntity(id = 3L, groupId = 2L),
                    ),
                ),
            ),
            stats = null,
        ).toDomain()
        val expectedScenario = ScenarioTestsData.getNewScenario(
            ScenarioTestsData.SCENARIO_ID,
            ScenarioTestsData.SCENARIO_NAME,
            eventCount = 3,
            stats = ScenarioTestsData.defaultStats(),
            eventGroups = listOf(
                EventGroupSummary(id = 2L.asIdentifier(), name = "First", eventCount = 2),
                EventGroupSummary(id = 1L.asIdentifier(), name = "Last", eventCount = 1),
            ),
        )

        assertEquals(expectedScenario, scenarioWithEvents)
    }

    @Test
    fun toDomain_from_CompleteScenario() {
        val content = CompleteScenario(
            scenario = ScenarioTestsData.getNewScenarioEntity(),
            eventGroups = listOf(
                CompleteEventGroupEntity(
                    group = EventTestsData.getNewEventGroupEntity(id = 2L, priority = 1),
                    events = listOf(
                        CompleteEventEntity(EventTestsData.getNewEventEntity(id = 2L, groupId = 2L), emptyList(), emptyList()),
                    ),
                ),
                CompleteEventGroupEntity(
                    group = EventTestsData.getNewEventGroupEntity(id = 1L, priority = 0),
                    events = listOf(
                        CompleteEventEntity(EventTestsData.getNewEventEntity(id = 1L, groupId = 1L), emptyList(), emptyList()),
                    ),
                ),
            ),
            counters = emptyList(),
        ).toDomain()

        assertEquals(
            ScenarioTestsData.getNewScenario(ScenarioTestsData.SCENARIO_ID, ScenarioTestsData.SCENARIO_NAME),
            content.scenario,
        )
        assertEquals(
            listOf(
                EventTestsData.getNewEventGroup(
                    id = 1L,
                    priority = 0,
                    events = listOf(EventTestsData.getNewEvent(id = 1L, groupId = 1L)),
                ),
                EventTestsData.getNewEventGroup(
                    id = 2L,
                    priority = 1,
                    events = listOf(EventTestsData.getNewEvent(id = 2L, groupId = 2L)),
                ),
            ),
            content.eventGroups,
        )
    }
}
