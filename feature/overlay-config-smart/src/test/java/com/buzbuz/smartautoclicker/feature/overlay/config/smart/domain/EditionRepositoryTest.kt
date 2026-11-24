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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestThirdPartyRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testEvent

import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class EditionRepositoryTest {

    private lateinit var editionRepository: EditionRepository

    @Before
    fun setUp() {
        editionRepository = EditionRepository(
            repository = mockk(relaxed = true),
            bitmapRepository = mockk(relaxed = true),
            displayConfigManager = mockk(relaxed = true),
            thirdPartyRepository = TestThirdPartyRepository(),
        )
    }

    @Test
    fun `intent is replaced with its extras`() {
        startIntentEdition(intent(extras = listOf(extra(1L), extra(2L))))
        val newIntent = intent(target = IntentTarget.entries.last(), extras = listOf(extra(3L)))

        editionRepository.updateEditedIntentAndExtras(newIntent)

        assertEquals(newIntent, editedAction())
    }

    @Test
    fun `extras edited after the replacement are added to the new ones`() {
        startIntentEdition(intent(extras = listOf(extra(1L))))
        editionRepository.updateEditedIntentAndExtras(intent(extras = listOf(extra(2L))))

        editionRepository.startIntentExtraEdition(extra(3L))
        editionRepository.upsertEditedIntentExtra()

        assertEquals(intent(extras = listOf(extra(2L), extra(3L))), editedAction())
    }

    @Test
    fun `intent is replaced by one without extras`() {
        startIntentEdition(intent(extras = listOf(extra(1L))))

        editionRepository.updateEditedIntentAndExtras(intent(extras = null))

        assertEquals(intent(extras = null), editedAction())
    }

    @Test
    fun `nothing is replaced when there is no event edited`() {
        editionRepository.updateEditedIntentAndExtras(intent(extras = null))

        assertNull(editedAction())
    }

    private fun startIntentEdition(intent: Intent) {
        editionRepository.startEventEdition(testEvent(id = EVENT_ID, actions = listOf(intent)))
        editionRepository.startActionEdition(intent)
    }

    private fun editedAction(): Action? =
        editionRepository.editionState.getEditedAction()

    private fun intent(target: IntentTarget = IntentTarget.RAW, extras: List<IntentExtra<out Any>>?) = Intent(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = "Intent",
        priority = 0,
        target = target,
        isBroadcast = true,
        extras = extras,
    )

    private fun extra(id: Long) = IntentExtra<Any>(
        id = Identifier(databaseId = id),
        actionId = ACTION_ID,
        key = "key$id",
        value = "value",
    )
}

private val EVENT_ID = Identifier(databaseId = 1L)
private val ACTION_ID = Identifier(databaseId = 2L)
