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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent

import android.content.ComponentName

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget

import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class IntentDraftsTest {

    private val drafts = IntentDrafts()
    private val componentName: ComponentName = mockk()
    private val extras = listOf(
        IntentExtra<Any>(id = Identifier(id = 3L), actionId = Identifier(id = 1L), key = "key", value = "value")
    )

    @Test
    fun `same target does not modify the intent`() {
        IntentTarget.entries.forEach { target ->
            val intent = fullIntent(target)

            assertSame(intent, drafts.switchTarget(intent, target))
        }
    }

    @Test
    fun `target never selected has no values`() {
        assertEquals(
            emptyIntent(IntentTarget.RAW),
            drafts.switchTarget(fullIntent(IntentTarget.START_APP), IntentTarget.RAW),
        )
    }

    @Test
    fun `values of all targets are kept`() {
        var intent = fullIntent(IntentTarget.entries.first())
        IntentTarget.entries.drop(1).forEach { target ->
            intent = drafts.switchTarget(intent, target).copy(appMessage = target.name, flags = target.ordinal)
        }

        assertEquals(
            fullIntent(IntentTarget.entries.first()),
            drafts.switchTarget(intent, IntentTarget.entries.first()).also { intent = it },
        )
        IntentTarget.entries.drop(1).forEach { target ->
            intent = drafts.switchTarget(intent, target)
            assertEquals(emptyIntent(target).copy(appMessage = target.name, flags = target.ordinal), intent)
        }
    }

    @Test
    fun `values common to all targets follow the switch`() {
        val renamed = drafts.switchTarget(fullIntent(IntentTarget.RAW), IntentTarget.START_APP).copy(name = "Renamed")

        assertEquals("Renamed", drafts.switchTarget(renamed, IntentTarget.RAW).name)
    }

    @Test
    fun `only the values of the application to start are saved`() {
        assertEquals(
            fullIntent(IntentTarget.START_APP).copy(isBroadcast = false, extras = null, appMessage = null),
            fullIntent(IntentTarget.START_APP).withSelectedTargetOnly(),
        )
    }

    @Test
    fun `only the values of the custom intent are saved`() {
        assertEquals(
            fullIntent(IntentTarget.RAW).copy(appMessage = null),
            fullIntent(IntentTarget.RAW).withSelectedTargetOnly(),
        )
    }

    @Test
    fun `only the message and the extras of an automation app are saved`() {
        IntentTarget.entries.filter { it.app != null }.forEach { target ->
            assertEquals(
                emptyIntent(target).copy(extras = extras, appMessage = "message"),
                fullIntent(target).withSelectedTargetOnly(),
            )
        }
    }

    private fun fullIntent(target: IntentTarget) = emptyIntent(target).copy(
        isBroadcast = true,
        intentAction = "com.example.ACTION",
        componentName = componentName,
        flags = 4,
        extras = extras,
        appMessage = "message",
    )

    private fun emptyIntent(target: IntentTarget) = Intent(
        id = Identifier(id = 1L),
        eventId = Identifier(id = 2L),
        name = "Intent",
        priority = 0,
        target = target,
        isBroadcast = false,
    )
}
