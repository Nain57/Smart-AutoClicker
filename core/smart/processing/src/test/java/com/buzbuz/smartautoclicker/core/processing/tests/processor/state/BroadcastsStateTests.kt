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
package com.buzbuz.smartautoclicker.core.processing.tests.processor.state

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Looper

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.BroadcastsState
import com.buzbuz.smartautoclicker.core.processing.utils.toTestEventGroups

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class BroadcastsStateTests {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private var broadcastsState: BroadcastsState? = null

    @After
    fun tearDown() {
        broadcastsState?.onProcessingStopped()
    }

    @Test
    fun broadcastReceived_systemAndRaw_fulfilled() {
        val system = newCondition(1L, BroadcastSource.SYSTEM, SYSTEM_ACTION)
        val raw = newCondition(2L, BroadcastSource.RAW, RAW_ACTION)
        val state = startState(system, raw)
        assertFalse(state.isBroadcastReceived(system))
        assertFalse(state.isBroadcastReceived(raw))

        sendBroadcast(SYSTEM_ACTION)
        sendBroadcast(RAW_ACTION)

        assertTrue(state.isBroadcastReceived(system))
        assertTrue(state.isBroadcastReceived(raw))
    }

    @Test
    fun broadcastReceived_automationApps_neverFulfilled() {
        val conditions = BroadcastSource.entries.filter { it.app != null }.mapIndexed { index, source ->
            newCondition(index + 1L, source, RAW_ACTION)
        }
        val state = startState(*conditions.toTypedArray())

        sendBroadcast(RAW_ACTION)

        conditions.forEach { assertFalse(state.isBroadcastReceived(it)) }
    }

    @Test
    fun broadcastReceived_automationAppWithSameActionAsRaw_neverFulfilled() {
        val raw = newCondition(1L, BroadcastSource.RAW, RAW_ACTION)
        val tasker = newCondition(2L, BroadcastSource.TASKER, RAW_ACTION)
        val state = startState(raw, tasker)

        sendBroadcast(RAW_ACTION)

        assertTrue(state.isBroadcastReceived(raw))
        assertFalse(state.isBroadcastReceived(tasker))
    }

    private fun startState(vararg conditions: TriggerCondition): BroadcastsState {
        val event = Event(
            id = Identifier(databaseId = 1L),
            groupId = Identifier(databaseId = 1L),
            name = "Event",
            actions = emptyList(),
            conditions = conditions.toList(),
            enabledOnStart = true,
            priority = 0,
            keepDetecting = false,
            cooldownMs = 0L,
        )

        return BroadcastsState(listOf(event).toTestEventGroups()).also { state ->
            broadcastsState = state
            state.onProcessingStarted(context)
        }
    }

    private fun sendBroadcast(action: String) {
        context.sendBroadcast(Intent(action))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun newCondition(id: Long, source: BroadcastSource, action: String) = TriggerCondition.OnBroadcastReceived(
        id = Identifier(databaseId = id),
        eventId = Identifier(databaseId = 1L),
        name = "Broadcast",
        priority = 0,
        source = source,
        intentAction = action,
        appMessage = if (source.app != null) "event" else null,
    )
}

private const val SYSTEM_ACTION = "android.intent.action.SCREEN_ON"
private const val RAW_ACTION = "com.test.ACTION"
