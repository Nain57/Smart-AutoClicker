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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class BroadcastReceivedDraftsTest {

    private val drafts = BroadcastReceivedDrafts()

    @Test
    fun `same source does not modify the condition`() {
        BroadcastSource.entries.forEach { source ->
            val condition = condition(source, "com.example.ACTION", "message")

            assertSame(condition, drafts.switchSource(condition, source))
        }
    }

    @Test
    fun `source never selected has no values`() {
        assertEquals(
            condition(BroadcastSource.RAW),
            drafts.switchSource(condition(BroadcastSource.SYSTEM, "com.example.ACTION"), BroadcastSource.RAW),
        )
    }

    @Test
    fun `values of all sources are kept`() {
        val sources = BroadcastSource.entries
        var condition = condition(sources.first(), sources.first().name, sources.first().name)
        sources.drop(1).forEach { source ->
            condition = drafts.switchSource(condition, source)
                .copy(intentAction = source.name, appMessage = source.name)
        }

        sources.forEach { source ->
            condition = drafts.switchSource(condition, source)
            assertEquals(condition(source, source.name, source.name), condition)
        }
    }

    @Test
    fun `values common to all sources follow the switch`() {
        val changed = drafts.switchSource(condition(BroadcastSource.SYSTEM), BroadcastSource.RAW)
            .copy(name = "Renamed", clearWhenVerified = false)

        assertEquals(
            condition(BroadcastSource.SYSTEM).copy(name = "Renamed", clearWhenVerified = false),
            drafts.switchSource(changed, BroadcastSource.SYSTEM),
        )
    }

    @Test
    fun `only the values of the source are saved`() {
        BroadcastSource.entries.forEach { source ->
            assertEquals(
                if (source.app != null) condition(source, appMessage = "message")
                else condition(source, intentAction = "com.example.ACTION"),
                condition(source, "com.example.ACTION", "message").withSelectedSourceOnly(),
            )
        }
    }

    private fun condition(source: BroadcastSource, intentAction: String = "", appMessage: String? = null) =
        TriggerCondition.OnBroadcastReceived(
            id = Identifier(id = 1L),
            eventId = Identifier(id = 2L),
            priority = 0,
            name = "Condition",
            source = source,
            intentAction = intentAction,
            appMessage = appMessage,
        )
}
