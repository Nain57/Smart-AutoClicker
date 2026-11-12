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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.ItemWithMissingReferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.GetConditionMissingReferencesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getConditionIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition.FixConditionCopyItem

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GetFixConditionCopyItemUseCaseTest {

    private val mockGetConditionMissingReferences: GetConditionMissingReferencesUseCase = mockk()

    private val useCase = GetFixConditionCopyItemUseCase(mockGetConditionMissingReferences)

    private val condition = TriggerCondition.OnTimerReached(
        id = Identifier(databaseId = 1L),
        eventId = Identifier(databaseId = 10L),
        priority = 0,
        name = "timer",
        durationMs = 500L,
        restartWhenReached = false,
    )

    @Test
    fun `condition without missing references is valid`() {
        mockMissingReferences(emptyList())

        assertEquals(
            FixConditionCopyItem(
                id = condition.id,
                icon = condition.getConditionIconRes(),
                name = "timer",
                missingReferences = emptyList(),
            ),
            useCase(condition),
        )
        assertTrue(useCase(condition).isValidForCopy)
    }

    @Test
    fun `condition with missing references is not valid`() {
        val missing = listOf(MissingCopyReference.CounterReference(name = "counter"))
        mockMissingReferences(missing)

        val item = useCase(condition)

        assertEquals(missing, item.missingReferences)
        assertFalse(item.isValidForCopy)
    }

    @Test
    fun `references are resolved against the copied events`() {
        val eventsToCopy: List<Event> = listOf(mockk())
        mockMissingReferences(emptyList())

        useCase(condition, eventsToCopy)

        verify { mockGetConditionMissingReferences(condition, eventsToCopy) }
    }

    @Test
    fun `references are resolved against no events by default`() {
        mockMissingReferences(emptyList())

        useCase(condition)

        verify { mockGetConditionMissingReferences(condition, emptyList()) }
    }

    private fun mockMissingReferences(missing: List<MissingCopyReference>) {
        every { mockGetConditionMissingReferences(condition, any()) } returns
                ItemWithMissingReferences.ConditionItem(condition, missing)
    }
}
