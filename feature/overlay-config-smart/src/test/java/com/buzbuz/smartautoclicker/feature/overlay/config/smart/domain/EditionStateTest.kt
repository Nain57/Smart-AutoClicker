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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain

import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.ScenarioEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testEvent

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EditionStateTest {

    private lateinit var editor: ScenarioEditor
    private lateinit var editionState: EditionState

    @Before
    fun setUp() {
        editor = ScenarioEditor()
        editionState = EditionState(editor)
    }

    // region isEditedEventGroupReferencedByAction

    @Test
    fun `group toggled by an event of another group is referenced`() {
        startGroupEdition(
            edited = group(GROUP_ID, event(EVENT_ID, GROUP_ID)),
            other = group(OTHER_GROUP_ID, event(OTHER_EVENT_ID, OTHER_GROUP_ID, toggle(GROUP_ID, ToggleTarget.EVENT_GROUP))),
        )

        assertTrue(editionState.isEditedEventGroupReferencedByAction())
    }

    @Test
    fun `empty group toggled by an event of another group is referenced`() {
        startGroupEdition(
            edited = group(GROUP_ID),
            other = group(OTHER_GROUP_ID, event(OTHER_EVENT_ID, OTHER_GROUP_ID, toggle(GROUP_ID, ToggleTarget.EVENT_GROUP))),
        )

        assertTrue(editionState.isEditedEventGroupReferencedByAction())
    }

    @Test
    fun `group events toggled by an event of another group are referenced`() {
        startGroupEdition(
            edited = group(GROUP_ID, event(EVENT_ID, GROUP_ID)),
            other = group(OTHER_GROUP_ID, event(OTHER_EVENT_ID, OTHER_GROUP_ID, toggle(EVENT_ID, ToggleTarget.EVENT))),
        )

        assertTrue(editionState.isEditedEventGroupReferencedByAction())
    }

    @Test
    fun `group toggled only by its own events is not referenced`() {
        startGroupEdition(
            edited = group(GROUP_ID, event(EVENT_ID, GROUP_ID, toggle(GROUP_ID, ToggleTarget.EVENT_GROUP))),
            other = group(OTHER_GROUP_ID, event(OTHER_EVENT_ID, OTHER_GROUP_ID)),
        )

        assertFalse(editionState.isEditedEventGroupReferencedByAction())
    }

    @Test
    fun `event toggle with the group id as event id does not reference the group`() {
        startGroupEdition(
            edited = group(GROUP_ID, event(EVENT_ID, GROUP_ID)),
            other = group(OTHER_GROUP_ID, event(OTHER_EVENT_ID, OTHER_GROUP_ID, toggle(GROUP_ID, ToggleTarget.EVENT))),
        )

        assertFalse(editionState.isEditedEventGroupReferencedByAction())
    }

    // endregion

    // region isEditedEventReferencedByAction

    @Test
    fun `event toggled by another event is referenced`() {
        val edited = event(EVENT_ID, GROUP_ID)
        startEventEdition(edited, event(OTHER_EVENT_ID, GROUP_ID, toggle(EVENT_ID, ToggleTarget.EVENT)))

        assertTrue(editionState.isEditedEventReferencedByAction())
    }

    @Test
    fun `group toggle with the event id as group id does not reference the event`() {
        val edited = event(EVENT_ID, GROUP_ID)
        startEventEdition(edited, event(OTHER_EVENT_ID, GROUP_ID, toggle(EVENT_ID, ToggleTarget.EVENT_GROUP)))

        assertFalse(editionState.isEditedEventReferencedByAction())
    }

    // endregion

    private fun startGroupEdition(edited: EventGroup, other: EventGroup) {
        editor.startEdition(SCENARIO, listOf(edited, other), emptyList())
        editor.startEventGroupEdition(edited)
    }

    private fun startEventEdition(edited: Event, other: Event) {
        editor.startEdition(SCENARIO, listOf(group(GROUP_ID, edited, other)), emptyList())
        editor.startEventEdition(edited)
    }

    private fun group(id: Identifier, vararg events: Event) = EventGroup(
        id = id,
        scenarioId = SCENARIO.id,
        name = "group",
        enabledOnStart = true,
        priority = 0,
        events = events.toList(),
    )

    private fun event(id: Identifier, groupId: Identifier, vararg toggles: EventToggle) = testEvent(
        id = id,
        groupId = groupId,
        actions =
            if (toggles.isEmpty()) emptyList()
            else listOf(
                ToggleEvent(
                    id = Identifier(databaseId = id.databaseId + ACTION_ID_OFFSET),
                    eventId = id,
                    priority = 0,
                    eventToggles = toggles.toList(),
                )
            ),
    )

    private fun toggle(targetId: Identifier, target: ToggleTarget) = EventToggle(
        id = Identifier(databaseId = 300L),
        actionId = Identifier(databaseId = 200L),
        toggleTarget = target,
        toggleTargetId = targetId,
        toggleType = ToggleEvent.ToggleType.ENABLE,
    )

    private companion object {
        val SCENARIO = Scenario(id = Identifier(databaseId = 1L), name = "scenario", detectionQuality = 0)
        val GROUP_ID = Identifier(databaseId = 10L)
        val OTHER_GROUP_ID = Identifier(databaseId = 11L)
        val EVENT_ID = Identifier(databaseId = 11L)
        val OTHER_EVENT_ID = Identifier(databaseId = 12L)
        const val ACTION_ID_OFFSET = 100L
    }
}
