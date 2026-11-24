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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class BroadcastFormatterTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun `short action name is the last part of the action`() {
        assertEquals("SCREEN_ON", "android.intent.action.SCREEN_ON".toShortActionName())
        assertEquals("ACTION", "ACTION".toShortActionName())
        assertEquals("com.example.", "com.example.".toShortActionName())
        assertEquals("", "".toShortActionName())
    }

    @Test
    fun `third party app condition is described with its app and message`() {
        BroadcastSource.entries.forEach { source ->
            val app = source.app ?: return@forEach

            assertEquals(
                "${context.getString(app.getTexts().nameRes)} · door_open",
                condition(source, appMessage = "door_open").getDescription(context),
            )
        }
    }

    @Test
    fun `system condition is described with the translated name of its event`() {
        assertEquals(
            context.getString(SystemBroadcast.SCREEN_ON.nameRes),
            condition(BroadcastSource.SYSTEM, SystemBroadcast.SCREEN_ON.action).getDescription(context),
        )
    }

    @Test
    fun `system condition with an unknown event is described with its action`() {
        assertEquals(
            context.getString(R.string.item_broadcast_received_details, "UNKNOWN"),
            condition(BroadcastSource.SYSTEM, "com.example.UNKNOWN").getDescription(context),
        )
    }

    @Test
    fun `custom condition is described with its action`() {
        assertEquals(
            context.getString(R.string.item_broadcast_received_details, "SCREEN_ON"),
            condition(BroadcastSource.RAW, SystemBroadcast.SCREEN_ON.action).getDescription(context),
        )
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
