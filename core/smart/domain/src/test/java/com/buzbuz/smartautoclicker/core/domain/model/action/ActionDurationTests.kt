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
package com.buzbuz.smartautoclicker.core.domain.model.action

import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ActionDurationTests {

    private val eventId = ActionTestsData.ACTION_EVENT_ID

    @Test
    fun clickDuration_isPressDuration() {
        val click = ActionTestsData.getNewClick(pressDuration = 250L, eventId = eventId)

        assertEquals(250L, click.getConfiguredDurationMs())
    }

    @Test
    fun pauseDuration_isPauseDuration() {
        val pause = ActionTestsData.getNewPause(pauseDuration = 500L, eventId = eventId)

        assertEquals(500L, pause.getConfiguredDurationMs())
    }

    @Test
    fun broadcastIntentDuration_isBroadcastDelay() {
        val intent = ActionTestsData.getNewIntent(isBroadcast = true, eventId = eventId)

        assertEquals(INTENT_BROADCAST_DELAY_MS, intent.getConfiguredDurationMs())
    }

    @Test
    fun activityIntentDuration_isStartActivityDelay() {
        val intent = ActionTestsData.getNewIntent(isBroadcast = false, eventId = eventId)

        assertEquals(INTENT_START_ACTIVITY_DELAY_MS, intent.getConfiguredDurationMs())
    }

    @Test
    fun gestureDuration_isGestureTotalDuration() {
        val gesture = ActionTestsData.getNewGesture(eventId = eventId)

        assertEquals(gesture.getDurationMs(), gesture.getConfiguredDurationMs())
    }

    @Test
    fun instantaneousActions_durationIsZero() {
        val actions = listOf(
            ActionTestsData.getNewToggleEvent(eventId = eventId),
            ActionTestsData.getNewChangeCounter(eventId = eventId),
            ActionTestsData.getNewNotification(eventId = eventId),
            ActionTestsData.getNewSystemAction(eventId = eventId),
            ActionTestsData.getNewSetText(eventId = eventId),
        )

        actions.forEach { action -> assertEquals(0L, action.getConfiguredDurationMs()) }
    }

    @Test
    fun totalDuration_isTheSumOfAllActions() {
        val actions = listOf(
            ActionTestsData.getNewClick(pressDuration = 250L, eventId = eventId),
            ActionTestsData.getNewPause(pauseDuration = 500L, eventId = eventId),
            ActionTestsData.getNewToggleEvent(eventId = eventId),
        )

        assertEquals(750L, actions.getConfiguredTotalDurationMs())
    }
}
