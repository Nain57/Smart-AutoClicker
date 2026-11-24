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
package com.buzbuz.smartautoclicker.core.domain.model.condition

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the [TriggerCondition]. */
class TriggerConditionTests {

    private companion object {
        private val APP_SOURCES = BroadcastSource.entries.filter { it.app != null }
        private val OTHER_SOURCES = BroadcastSource.entries.filter { it.app == null }
    }

    @Test
    fun source_app() {
        assertEquals(ThirdPartyApp.TASKER, BroadcastSource.TASKER.app)
        assertEquals(ThirdPartyApp.MACRODROID, BroadcastSource.MACRODROID.app)
        assertNull(BroadcastSource.SYSTEM.app)
        assertNull(BroadcastSource.RAW.app)
    }

    @Test
    fun source_oneForEachThirdPartyApp() {
        assertEquals(ThirdPartyApp.entries, APP_SOURCES.map { it.app })
    }

    @Test
    fun broadcastReceived_clearWhenVerifiedByDefault() {
        assertTrue(broadcast(BroadcastSource.RAW).clearWhenVerified)
    }

    @Test
    fun broadcastReceived_isComplete_app() = APP_SOURCES.forEach { source ->
        assertTrue(broadcast(source, intentAction = "", appMessage = "event").isComplete())
        assertFalse(broadcast(source, intentAction = "action", appMessage = "").isComplete())
        assertFalse(broadcast(source, intentAction = "action", appMessage = null).isComplete())
    }

    @Test
    fun broadcastReceived_isComplete_other() = OTHER_SOURCES.forEach { source ->
        assertTrue(broadcast(source, intentAction = "action").isComplete())
        assertFalse(broadcast(source, intentAction = "", appMessage = "event").isComplete())
    }

    @Test
    fun broadcastReceived_isComplete_withoutName() = BroadcastSource.entries.forEach { source ->
        val condition = broadcast(source, intentAction = "action", appMessage = "event")

        assertTrue(condition.isComplete())
        assertFalse(condition.copy(name = "").isComplete())
    }

    @Test
    fun broadcastReceived_hashCodeNoIds_differentForOtherValues() {
        val condition = broadcast(BroadcastSource.TASKER, appMessage = "event")

        assertNotEquals(condition.hashCodeNoIds(), condition.copy(source = BroadcastSource.MACRODROID).hashCodeNoIds())
        assertNotEquals(condition.hashCodeNoIds(), condition.copy(intentAction = "other").hashCodeNoIds())
        assertNotEquals(condition.hashCodeNoIds(), condition.copy(appMessage = "other").hashCodeNoIds())
        assertNotEquals(condition.hashCodeNoIds(), condition.copy(clearWhenVerified = false).hashCodeNoIds())
        assertNotEquals(condition.hashCodeNoIds(), condition.copy(name = "other").hashCodeNoIds())
    }

    @Test
    fun broadcastReceived_hashCodeNoIds_sameForOtherIds() {
        val condition = broadcast(BroadcastSource.RAW)

        assertEquals(condition.hashCodeNoIds(), condition.copy(id = OTHER_ID, eventId = OTHER_ID).hashCodeNoIds())
    }

    @Test
    fun counterReached_hashCodeNoIds_sameForOtherIds() {
        val condition = TriggerCondition.OnCounterCountReached(
            id = Identifier(databaseId = 1L),
            eventId = Identifier(databaseId = 2L),
            name = "Counter",
            priority = 0,
            counterName = "counter",
            comparisonOperation = ComparisonOperation.EQUALS,
            counterValue = CounterOperationValue.Number(1.0),
        )

        assertEquals(condition.hashCodeNoIds(), condition.copy(id = OTHER_ID, eventId = OTHER_ID).hashCodeNoIds())
        assertNotEquals(condition.hashCodeNoIds(), condition.copy(name = "other").hashCodeNoIds())
    }

    @Test
    fun timerReached_hashCodeNoIds_sameForOtherIds() {
        val condition = TriggerCondition.OnTimerReached(
            id = Identifier(databaseId = 1L),
            eventId = Identifier(databaseId = 2L),
            name = "Timer",
            priority = 0,
            durationMs = 10L,
            restartWhenReached = false,
        )

        assertEquals(condition.hashCodeNoIds(), condition.copy(id = OTHER_ID, eventId = OTHER_ID).hashCodeNoIds())
        assertNotEquals(condition.hashCodeNoIds(), condition.copy(name = "other").hashCodeNoIds())
    }

    private fun broadcast(source: BroadcastSource, intentAction: String = "action", appMessage: String? = null) =
        TriggerCondition.OnBroadcastReceived(
            id = Identifier(databaseId = 1L),
            eventId = Identifier(databaseId = 2L),
            name = "Broadcast",
            priority = 0,
            source = source,
            intentAction = intentAction,
            appMessage = appMessage,
        )
}

private val OTHER_ID = Identifier(databaseId = 42L)
