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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.ui.utils.formatDuration
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.TriggerConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toNaturalDisplayString

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetTriggerConditionUiItemUseCaseTest {

    private lateinit var context: Context
    private lateinit var useCase: GetTriggerConditionUiItemUseCase

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        useCase = GetTriggerConditionUiItemUseCase(context)
    }

    @Test
    fun `timer condition is displayed with its duration`() {
        assertEquals(
            TriggerConditionUiItem(
                id = CONDITION_ID,
                name = CONDITION_NAME,
                description = context.getString(R.string.item_timer_reached_details, formatDuration(DURATION_MS)),
                icon = R.drawable.ic_condition_timer_reached,
                isInError = false,
            ),
            useCase(timerCondition()),
        )
    }

    @Test
    fun `system event condition is displayed with the name of the event`() {
        val item = useCase(broadcastCondition())

        assertEquals(R.drawable.ic_condition_broadcast_received, item.icon)
        assertEquals(context.getString(SystemBroadcast.SCREEN_ON.nameRes), item.description)
    }

    @Test
    fun `custom broadcast condition is displayed with the last part of its action`() {
        val item = useCase(broadcastCondition().copy(source = BroadcastSource.RAW))

        assertEquals(R.drawable.ic_condition_broadcast_received, item.icon)
        assertEquals(context.getString(R.string.item_broadcast_received_details, "SCREEN_ON"), item.description)
    }

    @Test
    fun `counter condition is displayed with its comparison`() {
        val item = useCase(counterCondition())

        assertEquals(R.drawable.ic_condition_counter_reached, item.icon)
        assertEquals(
            context.getString(
                R.string.item_counter_reached_details,
                COUNTER_NAME,
                context.getString(R.string.comparison_operator_equals),
                CounterOperationValue.Number(3.0).toNaturalDisplayString(),
            ),
            item.description,
        )
    }

    @Test
    fun `incomplete condition is in error by default`() {
        assertTrue(useCase(timerCondition().copy(durationMs = 0)).isInError)
        assertTrue(useCase(broadcastCondition().copy(intentAction = "")).isInError)
    }

    @Test
    fun `error can be provided by the caller`() {
        assertTrue(useCase(timerCondition(), isInError = true).isInError)
        assertFalse(useCase(timerCondition().copy(durationMs = 0), isInError = false).isInError)
    }

    private fun timerCondition() = TriggerCondition.OnTimerReached(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        durationMs = DURATION_MS,
        restartWhenReached = false,
    )

    private fun broadcastCondition() = TriggerCondition.OnBroadcastReceived(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        source = BroadcastSource.SYSTEM,
        intentAction = "android.intent.action.SCREEN_ON",
    )

    private fun counterCondition() = TriggerCondition.OnCounterCountReached(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        counterName = COUNTER_NAME,
        comparisonOperation = ComparisonOperation.EQUALS,
        counterValue = CounterOperationValue.Number(3.0),
    )
}

private val CONDITION_ID = Identifier(id = 1L)
private val EVENT_ID = Identifier(id = 2L)
private const val CONDITION_NAME = "Condition"
private const val COUNTER_NAME = "Lives"
private const val DURATION_MS = 1500L
