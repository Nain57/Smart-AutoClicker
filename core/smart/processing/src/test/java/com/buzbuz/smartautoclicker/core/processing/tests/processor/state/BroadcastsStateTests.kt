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
import android.net.Uri
import android.os.Build
import android.os.Looper

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.BroadcastsState
import com.buzbuz.smartautoclicker.core.processing.utils.ProcessingData.newBroadcastCondition
import com.buzbuz.smartautoclicker.core.processing.utils.ProcessingData.newEvent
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
    fun received_systemAndRaw() {
        val system = newBroadcastCondition(1L, SYSTEM_ACTION, BroadcastSource.SYSTEM)
        val raw = newBroadcastCondition(2L, RAW_ACTION, BroadcastSource.RAW)
        val state = startState(system, raw)
        assertFalse(state.isBroadcastReceived(system.id))
        assertFalse(state.isBroadcastReceived(raw.id))

        sendBroadcast(SYSTEM_ACTION)
        sendBroadcast(RAW_ACTION)

        assertTrue(state.isBroadcastReceived(system.id))
        assertTrue(state.isBroadcastReceived(raw.id))
    }

    @Test
    fun received_otherAction_notReceived() {
        val raw = newBroadcastCondition(1L, RAW_ACTION)
        val system = newBroadcastCondition(2L, SYSTEM_ACTION, BroadcastSource.SYSTEM)
        val state = startState(raw, system)

        sendBroadcast(SYSTEM_ACTION)

        assertFalse(state.isBroadcastReceived(raw.id))
    }

    @Test
    fun received_automationApps_neverReceived() {
        val conditions = BroadcastSource.entries.filter { it.app != null }.mapIndexed { index, source ->
            newBroadcastCondition(index + 1L, RAW_ACTION, source)
        }
        val state = startState(*conditions.toTypedArray())

        sendBroadcast(RAW_ACTION)

        conditions.forEach { condition ->
            assertFalse(state.isBroadcastReceived(condition.id))
            assertFalse(state.consumeReceivedBroadcast(condition.id))
        }
    }

    @Test
    fun received_automationAppWithSameActionAsRaw_neverReceived() {
        val raw = newBroadcastCondition(1L, RAW_ACTION)
        val tasker = newBroadcastCondition(2L, RAW_ACTION, BroadcastSource.TASKER)
        val state = startState(raw, tasker)

        sendBroadcast(RAW_ACTION)

        assertTrue(state.isBroadcastReceived(raw.id))
        assertFalse(state.isBroadcastReceived(tasker.id))
    }

    @Test
    fun isBroadcastReceived_staysPending() {
        val condition = newBroadcastCondition(1L, RAW_ACTION)
        val state = startState(condition)

        sendBroadcast(RAW_ACTION)

        assertTrue(state.isBroadcastReceived(condition.id))
        assertTrue(state.isBroadcastReceived(condition.id))
    }

    @Test
    fun consume_trueOncePerReception() {
        val condition = newBroadcastCondition(1L, RAW_ACTION)
        val state = startState(condition)
        assertFalse(state.consumeReceivedBroadcast(condition.id))

        sendBroadcast(RAW_ACTION)
        assertTrue(state.consumeReceivedBroadcast(condition.id))
        assertFalse(state.consumeReceivedBroadcast(condition.id))

        sendBroadcast(RAW_ACTION)
        assertTrue(state.consumeReceivedBroadcast(condition.id))
    }

    @Test
    fun consume_severalReceptionsPending_trueOnce() {
        val condition = newBroadcastCondition(1L, RAW_ACTION)
        val state = startState(condition)

        sendBroadcast(RAW_ACTION)
        sendBroadcast(RAW_ACTION)

        assertTrue(state.consumeReceivedBroadcast(condition.id))
        assertFalse(state.consumeReceivedBroadcast(condition.id))
    }

    @Test
    fun consume_sameActionOnOtherConditions_notConsumed() {
        val condition = newBroadcastCondition(1L, RAW_ACTION)
        val other = newBroadcastCondition(2L, RAW_ACTION)
        val state = startState(condition, other)

        sendBroadcast(RAW_ACTION)
        state.consumeReceivedBroadcast(condition.id)

        assertTrue(state.consumeReceivedBroadcast(other.id))
    }

    @Test
    fun clear_onlyTheCondition() {
        val condition = newBroadcastCondition(1L, RAW_ACTION)
        val other = newBroadcastCondition(2L, RAW_ACTION)
        val state = startState(condition, other)

        sendBroadcast(RAW_ACTION)
        state.clearReceivedBroadcast(condition.id)

        assertFalse(state.isBroadcastReceived(condition.id))
        assertTrue(state.isBroadcastReceived(other.id))
    }

    @Test
    fun stopped_clearedAndNotReceivedAnymore() {
        val condition = newBroadcastCondition(1L, RAW_ACTION)
        val state = startState(condition)
        sendBroadcast(RAW_ACTION)

        state.onProcessingStopped()
        assertFalse(state.isBroadcastReceived(condition.id))

        sendBroadcast(RAW_ACTION)
        assertFalse(state.isBroadcastReceived(condition.id))
    }

    @Test
    fun restarted_onlyReceivedSinceRestart() {
        val condition = newBroadcastCondition(1L, RAW_ACTION)
        val state = startState(condition)
        sendBroadcast(RAW_ACTION)
        state.onProcessingStopped()
        sendBroadcast(RAW_ACTION)

        state.onProcessingStarted(context)
        assertFalse(state.isBroadcastReceived(condition.id))

        sendBroadcast(RAW_ACTION)
        assertTrue(state.isBroadcastReceived(condition.id))
    }

    @Test
    fun noConditions_startAndStop() {
        startState().onProcessingStopped()
    }

    @Test
    fun sticky_initialOne_ignored() {
        sendStickyBroadcast(STICKY_ACTION)
        val condition = newBroadcastCondition(1L, STICKY_ACTION, BroadcastSource.SYSTEM)

        val state = startState(condition)
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(state.isBroadcastReceived(condition.id))
    }

    @Test
    fun sticky_sentAfterStart_received() {
        sendStickyBroadcast(STICKY_ACTION)
        val condition = newBroadcastCondition(1L, STICKY_ACTION, BroadcastSource.SYSTEM)
        val state = startState(condition)

        sendStickyBroadcast(STICKY_ACTION)

        assertTrue(state.isBroadcastReceived(condition.id))
    }

    @Test
    fun dataScheme_received() {
        val application = newBroadcastCondition(1L, PACKAGE_ACTION, BroadcastSource.SYSTEM)
        val media = newBroadcastCondition(2L, MEDIA_ACTION, BroadcastSource.SYSTEM)
        val state = startState(application, media)

        sendBroadcast(PACKAGE_ACTION, "package:com.test")
        assertTrue(state.isBroadcastReceived(application.id))
        assertFalse(state.isBroadcastReceived(media.id))

        sendBroadcast(MEDIA_ACTION, "file:///storage")
        assertTrue(state.isBroadcastReceived(media.id))
    }

    @Test
    fun dataScheme_raw_received() {
        val condition = newBroadcastCondition(1L, PACKAGE_ACTION, BroadcastSource.RAW)
        val state = startState(condition)

        sendBroadcast(PACKAGE_ACTION, "package:com.test")

        assertTrue(state.isBroadcastReceived(condition.id))
    }

    @Test
    fun dataScheme_mixedWithoutScheme_allReceived() {
        val application = newBroadcastCondition(1L, PACKAGE_ACTION, BroadcastSource.SYSTEM)
        val system = newBroadcastCondition(2L, SYSTEM_ACTION, BroadcastSource.SYSTEM)
        val raw = newBroadcastCondition(3L, RAW_ACTION)
        val state = startState(application, system, raw)

        sendBroadcast(PACKAGE_ACTION, "package:com.test")
        sendBroadcast(SYSTEM_ACTION)
        sendBroadcast(RAW_ACTION)

        assertTrue(state.isBroadcastReceived(application.id))
        assertTrue(state.isBroadcastReceived(system.id))
        assertTrue(state.isBroadcastReceived(raw.id))
    }

    @Test
    fun dataScheme_stopped_notReceivedAnymore() {
        val application = newBroadcastCondition(1L, PACKAGE_ACTION, BroadcastSource.SYSTEM)
        val raw = newBroadcastCondition(2L, RAW_ACTION)
        val state = startState(application, raw)

        state.onProcessingStopped()
        sendBroadcast(PACKAGE_ACTION, "package:com.test")
        sendBroadcast(RAW_ACTION)

        assertFalse(state.isBroadcastReceived(application.id))
        assertFalse(state.isBroadcastReceived(raw.id))
    }

    private fun startState(vararg conditions: TriggerCondition): BroadcastsState {
        val event = newEvent().copy(conditions = conditions.toList())

        return BroadcastsState(listOf(event).toTestEventGroups()).also { state ->
            broadcastsState = state
            state.onProcessingStarted(context)
        }
    }

    private fun sendBroadcast(action: String, data: String? = null) {
        context.sendBroadcast(Intent(action, data?.let(Uri::parse)))
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Suppress("DEPRECATION", "MissingPermission") // What the system does
    private fun sendStickyBroadcast(action: String) {
        context.sendStickyBroadcast(Intent(action))
        shadowOf(Looper.getMainLooper()).idle()
    }
}

private const val SYSTEM_ACTION = Intent.ACTION_SCREEN_ON
private const val STICKY_ACTION = Intent.ACTION_HEADSET_PLUG
private const val PACKAGE_ACTION = Intent.ACTION_PACKAGE_ADDED
private const val MEDIA_ACTION = Intent.ACTION_MEDIA_MOUNTED
private const val RAW_ACTION = "com.test.ACTION"
