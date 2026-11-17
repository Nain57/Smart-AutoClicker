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
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference

import android.util.Log

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ReplaceMissingEventToggleReferenceUseCaseTest {

    private lateinit var useCase: ReplaceMissingEventToggleReferenceUseCase

    private val missingRef = MissingCopyReference.EventToggleReference("Missing Event")
    private val missingGroupRef = MissingCopyReference.EventToggleReference("Missing Group", ToggleTarget.EVENT_GROUP)

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.e(any(), any()) } returns 0
        useCase = ReplaceMissingEventToggleReferenceUseCase()
    }

    @Test
    fun `replace event toggles in toggle event action`() {
        val action = toggleEvent(toggles = listOf(eventToggle(toggleTargetId = OLD_EVENT_ID)))
        val replacementToggle = eventToggle(toggleTargetId = NEW_EVENT_ID)

        val result = useCase(action, missingRef, listOf(replacementToggle)) as ToggleEvent
        assertEquals(listOf(replacementToggle), result.eventToggles)
    }

    @Test
    fun `replacement toggles replaces full list not just one toggle`() {
        val toggle1 = eventToggle(toggleTargetId = OLD_EVENT_ID)
        val toggle2 = eventToggle(toggleTargetId = Identifier(databaseId = 99L))
        val action = toggleEvent(toggles = listOf(toggle1, toggle2))
        val newToggle = eventToggle(toggleTargetId = NEW_EVENT_ID)

        val result = useCase(action, missingRef, listOf(newToggle)) as ToggleEvent
        assertEquals(listOf(newToggle), result.eventToggles)
    }

    @Test
    fun `replacing event toggles keeps group toggles`() {
        val groupToggle = eventToggle(toggleTargetId = GROUP_ID, target = ToggleTarget.EVENT_GROUP)
        val action = toggleEvent(toggles = listOf(eventToggle(toggleTargetId = OLD_EVENT_ID), groupToggle))
        val newToggle = eventToggle(toggleTargetId = NEW_EVENT_ID)

        val result = useCase(action, missingRef, listOf(newToggle)) as ToggleEvent
        assertEquals(listOf(groupToggle, newToggle), result.eventToggles)
    }

    @Test
    fun `replacing group toggles keeps event toggles`() {
        val eventToggle = eventToggle(toggleTargetId = OLD_EVENT_ID)
        val oldGroupToggle = eventToggle(toggleTargetId = GROUP_ID, target = ToggleTarget.EVENT_GROUP)
        val newGroupToggle = eventToggle(toggleTargetId = NEW_GROUP_ID, target = ToggleTarget.EVENT_GROUP)
        val action = toggleEvent(toggles = listOf(eventToggle, oldGroupToggle))

        val result = useCase(action, missingGroupRef, listOf(newGroupToggle)) as ToggleEvent
        assertEquals(listOf(eventToggle, newGroupToggle), result.eventToggles)
    }

    @Test
    fun `replacement toggles of another target kind are ignored`() {
        val action = toggleEvent(toggles = listOf(eventToggle(toggleTargetId = OLD_EVENT_ID)))
        val newEventToggle = eventToggle(toggleTargetId = NEW_EVENT_ID)
        val newGroupToggle = eventToggle(toggleTargetId = NEW_GROUP_ID, target = ToggleTarget.EVENT_GROUP)

        val result = useCase(action, missingRef, listOf(newEventToggle, newGroupToggle)) as ToggleEvent
        assertEquals(listOf(newEventToggle), result.eventToggles)
    }

    @Test
    fun `non-toggle-event action returns null`() {
        val pause = mockk<Pause>(relaxed = true)

        assertNull(useCase(pause, missingRef, emptyList()))
    }

    private fun eventToggle(toggleTargetId: Identifier?, target: ToggleTarget = ToggleTarget.EVENT) = EventToggle(
        id = Identifier(databaseId = 1L),
        actionId = ACTION_ID,
        toggleTarget = target,
        toggleTargetId = toggleTargetId,
        toggleType = ToggleEvent.ToggleType.ENABLE,
    )

    private fun toggleEvent(toggles: List<EventToggle>) = ToggleEvent(
        id = ACTION_ID,
        eventId = EVENT_ID,
        priority = 0,
        toggleAll = false,
        eventToggles = toggles,
    )

    private companion object {
        val ACTION_ID = Identifier(databaseId = 1L)
        val EVENT_ID = Identifier(databaseId = 10L)
        val OLD_EVENT_ID = Identifier(databaseId = 30L)
        val NEW_EVENT_ID = Identifier(databaseId = 31L)
        val GROUP_ID = Identifier(databaseId = 40L)
        val NEW_GROUP_ID = Identifier(databaseId = 41L)
    }
}
