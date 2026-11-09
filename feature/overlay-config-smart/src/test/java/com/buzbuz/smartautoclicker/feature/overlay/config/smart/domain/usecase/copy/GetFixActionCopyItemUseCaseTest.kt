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
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.ItemWithMissingReferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.GetActionMissingReferencesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetActionUiItemUseCase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GetFixActionCopyItemUseCaseTest {

    private val mockGetActionMissingReferences: GetActionMissingReferencesUseCase = mockk()
    private val mockGetActionUiItem: GetActionUiItemUseCase = mockk()

    private val useCase = GetFixActionCopyItemUseCase(mockGetActionMissingReferences, mockGetActionUiItem)

    private val action = Pause(
        id = Identifier(databaseId = 1L),
        eventId = Identifier(databaseId = 10L),
        name = "pause",
        priority = 0,
        pauseDuration = 500L,
    )
    private val uiAction: ActionUiItem = mockk()

    @Test
    fun `action without missing references is valid`() = runTest {
        mockMissingReferences(emptyList())
        every { mockGetActionUiItem(action, null, false) } returns uiAction

        val item = useCase(action, emptyList())

        assertSame(uiAction, item.uiAction)
        assertTrue(item.missingReferences.isEmpty())
        assertTrue(item.isValidForCopy)
    }

    @Test
    fun `action with missing references is displayed in error`() = runTest {
        val missing = listOf(MissingCopyReference.CounterReference(name = "counter"))
        mockMissingReferences(missing)
        every { mockGetActionUiItem(action, null, true) } returns uiAction

        val item = useCase(action, emptyList())

        assertSame(uiAction, item.uiAction)
        assertEquals(missing, item.missingReferences)
        assertFalse(item.isValidForCopy)
    }

    @Test
    fun `references are resolved against the copied events and described with the parent`() = runTest {
        val eventsToCopy: List<Event> = listOf(mockk())
        val parent: Event = mockk()
        mockMissingReferences(emptyList())
        every { mockGetActionUiItem(action, parent, false) } returns uiAction

        useCase(action, eventsToCopy, parent)

        coVerify { mockGetActionMissingReferences(action, eventsToCopy) }
        verify { mockGetActionUiItem(action, parent, false) }
    }

    private fun mockMissingReferences(missing: List<MissingCopyReference>) {
        coEvery { mockGetActionMissingReferences(action, any()) } returns
                ItemWithMissingReferences.ActionItem(action, missing)
    }
}
