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

import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.ProcessingState
import com.buzbuz.smartautoclicker.core.processing.utils.ProcessingData.newBroadcastCondition
import com.buzbuz.smartautoclicker.core.processing.utils.ProcessingData.newEvent
import com.buzbuz.smartautoclicker.core.processing.utils.toTestEventGroups
import com.buzbuz.smartautoclicker.core.processing.utils.TestAutomationRepository

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Tests the effect of the events state on the pending broadcasts receptions. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ProcessingStateTests {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val condition = newBroadcastCondition(1L, ACTION)
    private val otherCondition = newBroadcastCondition(2L, ACTION)

    private lateinit var processingState: ProcessingState

    @After
    fun tearDown() {
        processingState.onProcessingStopped()
    }

    @Test
    fun eventEnabled_receptionCleared() {
        val event = event(enabledOnStart = false)
        startState(event)
        sendBroadcast()

        processingState.enableEvent(event.id)
        assertFalse(processingState.isBroadcastReceived(condition.id))

        sendBroadcast()
        assertTrue(processingState.isBroadcastReceived(condition.id))
    }

    @Test
    fun eventDisabled_receptionCleared() {
        val event = event()
        startState(event)
        sendBroadcast()

        processingState.disableEvent(event.id)

        assertFalse(processingState.isBroadcastReceived(condition.id))
    }

    @Test
    fun eventDisabledThenEnabled_receivedInBetween_receptionCleared() {
        val event = event()
        startState(event)

        processingState.disableEvent(event.id)
        sendBroadcast()
        processingState.enableEvent(event.id)

        assertFalse(processingState.isBroadcastReceived(condition.id))
    }

    @Test
    fun eventEnabled_alreadyEnabled_receptionKept() {
        val event = event()
        startState(event)
        sendBroadcast()

        processingState.enableEvent(event.id)

        assertTrue(processingState.isBroadcastReceived(condition.id))
    }

    @Test
    fun eventDisabled_otherEventReceptionKept() {
        val event = event()
        startState(event, otherEvent())
        sendBroadcast()

        processingState.disableEvent(event.id)

        assertTrue(processingState.isBroadcastReceived(otherCondition.id))
    }

    @Test
    fun groupToggled_receptionsCleared() {
        val event = event()
        startState(event, otherEvent())
        sendBroadcast()

        processingState.disableGroup(event.groupId)
        assertFalse(processingState.isBroadcastReceived(condition.id))
        assertFalse(processingState.isBroadcastReceived(otherCondition.id))

        sendBroadcast()
        processingState.enableGroup(event.groupId)
        assertFalse(processingState.isBroadcastReceived(condition.id))
        assertFalse(processingState.isBroadcastReceived(otherCondition.id))
    }

    @Test
    fun cooldownStartedAndRemoved_receptionKept() {
        val event = event()
        startState(event)
        processingState.startCooldownIfNeeded(event, System.currentTimeMillis(), minDurationMs = 60_000L)
        sendBroadcast()

        processingState.removeCooldown(event)

        assertTrue(processingState.isBroadcastReceived(condition.id))
    }

    @Test
    fun processingStopped_receptionCleared() {
        startState(event())
        sendBroadcast()

        processingState.onProcessingStopped()

        assertFalse(processingState.isBroadcastReceived(condition.id))
    }

    private fun event(enabledOnStart: Boolean = true): Event =
        newEvent(id = 1L, enableOnStart = enabledOnStart).copy(conditions = listOf(condition))

    private fun otherEvent(): Event =
        newEvent(id = 2L).copy(conditions = listOf(otherCondition))

    private fun startState(vararg events: Event) {
        processingState = ProcessingState(
            eventGroups = events.toList().toTestEventGroups(),
            counters = emptyList(),
            automationRepository = TestAutomationRepository,
            progressListener = null,
        )
        processingState.onProcessingStarted(context)
    }

    private fun sendBroadcast() {
        context.sendBroadcast(Intent(ACTION))
        shadowOf(Looper.getMainLooper()).idle()
    }
}

private const val ACTION = "com.test.ACTION"
