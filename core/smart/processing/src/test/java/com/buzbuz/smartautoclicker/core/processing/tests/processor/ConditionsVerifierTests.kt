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
package com.buzbuz.smartautoclicker.core.processing.tests.processor

import android.graphics.Point
import android.graphics.Rect
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.detection.DetectionResult
import com.buzbuz.smartautoclicker.core.detection.ImageDetector
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.processing.data.processor.ConditionsResults
import com.buzbuz.smartautoclicker.core.processing.data.processor.ConditionsVerifier
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.ProcessingState
import com.buzbuz.smartautoclicker.core.processing.data.scaling.ScalingManager
import com.buzbuz.smartautoclicker.core.processing.data.scaling.ScreenConditionScalingInfo
import com.buzbuz.smartautoclicker.core.processing.domain.model.ProcessedConditionResult
import com.buzbuz.smartautoclicker.core.processing.utils.ProcessingData.newBroadcastCondition

import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.robolectric.annotation.Config

/** Tests the evaluation of the conditions expression of an event by the [ConditionsVerifier]. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ConditionsVerifierTests {

    @Mock private lateinit var mockProcessingState: ProcessingState
    @Mock private lateinit var mockImageDetector: ImageDetector
    @Mock private lateinit var mockScalingManager: ScalingManager

    private lateinit var verifier: ConditionsVerifier

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        verifier = ConditionsVerifier(
            state = mockProcessingState,
            imageDetector = mockImageDetector,
            scalingManager = mockScalingManager,
            bitmapSupplier = { _, _, _ -> null },
        )
    }

    /** A condition fulfilled if [fulfilled], whose verification has no side effect. */
    private fun condition(
        id: Long,
        fulfilled: Boolean,
        operator: Int = AND,
        open: Int = 0,
        close: Int = 0,
    ): TriggerCondition.OnCounterCountReached {
        val counterName = "counter$id"
        whenever(mockProcessingState.getCounterValue(counterName)).thenReturn(if (fulfilled) 1.0 else 0.0)

        return TriggerCondition.OnCounterCountReached(
            id = Identifier(databaseId = id),
            eventId = EVENT_ID,
            name = "Condition $id",
            priority = 0,
            counterName = counterName,
            comparisonOperation = ComparisonOperation.EQUALS,
            counterValue = CounterOperationValue.Number(1.0),
            link = ConditionLink(operator, open, close),
        )
    }

    private fun timerCondition(id: Long, restartWhenReached: Boolean, operator: Int): TriggerCondition.OnTimerReached {
        val condition = TriggerCondition.OnTimerReached(
            id = Identifier(databaseId = id),
            eventId = EVENT_ID,
            name = "Timer $id",
            priority = 0,
            durationMs = 1_000L,
            restartWhenReached = restartWhenReached,
            link = ConditionLink(operator = operator),
        )
        // Timer end in the past, it is reached once verified
        whenever(mockProcessingState.getTimerEndMs(condition.id)).thenReturn(0L)

        return condition
    }

    private fun imageCondition(id: Long, operator: Int): ScreenCondition.Image =
        ScreenCondition.Image(
            id = Identifier(databaseId = id),
            eventId = EVENT_ID,
            name = "Image $id",
            priority = 0,
            threshold = 10,
            shouldBeDetected = true,
            path = "path",
            area = Rect(0, 0, 10, 10),
            detectionType = EXACT,
            link = ConditionLink(operator = operator),
        )

    /** A number condition fulfilled by a number greater than [NUMBER_OPERAND], if [shouldBeDetected]. */
    private fun numberCondition(
        id: Long,
        shouldBeDetected: Boolean,
        counterValue: CounterOperationValue = CounterOperationValue.Number(NUMBER_OPERAND),
    ): ScreenCondition.Number {
        val condition = ScreenCondition.Number(
            id = Identifier(databaseId = id),
            eventId = EVENT_ID,
            name = "Number $id",
            priority = 0,
            threshold = 10,
            shouldBeDetected = shouldBeDetected,
            detectionArea = NUMBER_DETECTION_AREA,
            comparisonOperation = ComparisonOperation.GREATER,
            counterValue = counterValue,
        )
        whenever(mockScalingManager.getScreenConditionScalingInfo(condition))
            .thenReturn(ScreenConditionScalingInfo.Number(condition, NUMBER_DETECTION_AREA))
        whenever(mockScalingManager.scaleUpDetectionResult(any())).thenReturn(Point())

        return condition
    }

    /** @param number the number read on screen, null if there is none. */
    private fun mockDetectedNumber(number: Double?) {
        whenever(mockImageDetector.detectNumber(any(), any(), any())).thenReturn(
            if (number == null) DetectionResult()
            else DetectionResult(isDetected = true, numberDetected = number)
        )
    }

    private fun assertFulfilled(expected: Boolean, results: ConditionsResults) {
        assertEquals("Invalid fulfilled state", expected, results.fulfilled)
    }

    /** Only [conditions] have a result, in this order. */
    private fun assertEvaluated(results: ConditionsResults, vararg conditions: Condition) {
        assertEquals(
            "Invalid evaluated conditions",
            conditions.map { it.id },
            results.getAllConditionsResults().map { result ->
                when (result) {
                    is ProcessedConditionResult.Screen -> result.condition.id
                    is ProcessedConditionResult.Trigger -> result.condition.id
                }
            },
        )
    }

    @Test
    fun singleCondition_fulfilled() = runTest {
        val a = condition(1, fulfilled = true)

        val results = verifier.verifyConditions(listOf(a))

        assertFulfilled(true, results)
        assertEvaluated(results, a)
    }

    @Test
    fun singleCondition_notFulfilled() = runTest {
        val a = condition(1, fulfilled = false)

        val results = verifier.verifyConditions(listOf(a))

        assertFulfilled(false, results)
        assertEvaluated(results, a)
    }

    @Test
    fun noConditions_notFulfilled() = runTest {
        val results = verifier.verifyConditions(emptyList())

        assertFulfilled(false, results)
        assertEvaluated(results)
    }

    @Test
    fun and_allFulfilled() = runTest {
        val a = condition(1, fulfilled = true)
        val b = condition(2, fulfilled = true)
        val c = condition(3, fulfilled = true)

        val results = verifier.verifyConditions(listOf(a, b, c))

        assertFulfilled(true, results)
        assertEvaluated(results, a, b, c)
    }

    @Test
    fun and_firstUnfulfilled_skipsTheOthers() = runTest {
        val a = condition(1, fulfilled = false)
        val b = condition(2, fulfilled = true)
        val c = condition(3, fulfilled = true)

        val results = verifier.verifyConditions(listOf(a, b, c))

        assertFulfilled(false, results)
        assertEvaluated(results, a)
    }

    @Test
    fun or_firstFulfilled_skipsTheOthers() = runTest {
        val a = condition(1, fulfilled = true)
        val b = condition(2, fulfilled = false, operator = OR)
        val c = condition(3, fulfilled = false, operator = OR)

        val results = verifier.verifyConditions(listOf(a, b, c))

        assertFulfilled(true, results)
        assertEvaluated(results, a)
    }

    @Test
    fun or_noneFulfilled() = runTest {
        val a = condition(1, fulfilled = false)
        val b = condition(2, fulfilled = false, operator = OR)

        val results = verifier.verifyConditions(listOf(a, b))

        assertFulfilled(false, results)
        assertEvaluated(results, a, b)
    }

    @Test
    fun precedence_andThenOr_andBindsTighter() = runTest {
        // A AND B OR C = (A AND B) OR C. Read as A AND (B OR C), it would not be fulfilled.
        val a = condition(1, fulfilled = false)
        val b = condition(2, fulfilled = true)
        val c = condition(3, fulfilled = true, operator = OR)

        val results = verifier.verifyConditions(listOf(a, b, c))

        assertFulfilled(true, results)
        assertEvaluated(results, a, c)
    }

    @Test
    fun precedence_orThenAnd_andBindsTighter() = runTest {
        // A OR B AND C = A OR (B AND C). Read as (A OR B) AND C, it would not be fulfilled.
        val a = condition(1, fulfilled = true)
        val b = condition(2, fulfilled = true, operator = OR)
        val c = condition(3, fulfilled = false)

        val results = verifier.verifyConditions(listOf(a, b, c))

        assertFulfilled(true, results)
        assertEvaluated(results, a)
    }

    @Test
    fun precedence_orThenAnd_evaluatesTheAndBranch() = runTest {
        // A OR B AND C = A OR (B AND C)
        val a = condition(1, fulfilled = false)
        val b = condition(2, fulfilled = true, operator = OR)
        val c = condition(3, fulfilled = false)

        val results = verifier.verifyConditions(listOf(a, b, c))

        assertFulfilled(false, results)
        assertEvaluated(results, a, b, c)
    }

    @Test
    fun parentheses_overridePrecedence() = runTest {
        // (A OR B) AND C
        val a = condition(1, fulfilled = true, open = 1)
        val b = condition(2, fulfilled = true, operator = OR, close = 1)
        val c = condition(3, fulfilled = false)

        val results = verifier.verifyConditions(listOf(a, b, c))

        assertFulfilled(false, results)
        assertEvaluated(results, a, c)
    }

    @Test
    fun parentheses_unfulfilledGroup_skipsTheAndOperand() = runTest {
        // (A OR B) AND C
        val a = condition(1, fulfilled = false, open = 1)
        val b = condition(2, fulfilled = false, operator = OR, close = 1)
        val c = condition(3, fulfilled = true)

        val results = verifier.verifyConditions(listOf(a, b, c))

        assertFulfilled(false, results)
        assertEvaluated(results, a, b)
    }

    @Test
    fun parentheses_nested() = runTest {
        // ((A OR B) AND C) OR D
        val a = condition(1, fulfilled = false, open = 2)
        val b = condition(2, fulfilled = true, operator = OR, close = 1)
        val c = condition(3, fulfilled = false, close = 1)
        val d = condition(4, fulfilled = true, operator = OR)

        val results = verifier.verifyConditions(listOf(a, b, c, d))

        assertFulfilled(true, results)
        assertEvaluated(results, a, b, c, d)
    }

    @Test
    fun parentheses_nested_fulfilledGroup_skipsTheLastOr() = runTest {
        // ((A OR B) AND C) OR D
        val a = condition(1, fulfilled = true, open = 2)
        val b = condition(2, fulfilled = false, operator = OR, close = 1)
        val c = condition(3, fulfilled = true, close = 1)
        val d = condition(4, fulfilled = false, operator = OR)

        val results = verifier.verifyConditions(listOf(a, b, c, d))

        assertFulfilled(true, results)
        assertEvaluated(results, a, c)
    }

    @Test
    fun parentheses_aroundTheWholeExpression() = runTest {
        // (A AND B)
        val a = condition(1, fulfilled = true, open = 1)
        val b = condition(2, fulfilled = true, close = 1)

        val results = verifier.verifyConditions(listOf(a, b))

        assertFulfilled(true, results)
        assertEvaluated(results, a, b)
    }

    @Test
    fun invalidExpression_notFulfilled_nothingEvaluated() = runTest {
        // (A AND B, the parenthesis is never closed
        val a = condition(1, fulfilled = true, open = 1)
        val b = condition(2, fulfilled = true)

        val results = verifier.verifyConditions(listOf(a, b))

        assertFulfilled(false, results)
        assertEvaluated(results)
    }

    @Test
    fun invalidExpression_tooManyParentheses_notFulfilled() = runTest {
        val a = condition(1, fulfilled = true, open = 4)
        val b = condition(2, fulfilled = true, close = 4)

        val results = verifier.verifyConditions(listOf(a, b))

        assertFulfilled(false, results)
        assertEvaluated(results)
    }

    @Test
    fun resultsAreResetBetweenVerifications() = runTest {
        val a = condition(1, fulfilled = false)
        val b = condition(2, fulfilled = true, operator = OR)
        verifier.verifyConditions(listOf(a, b))

        val c = condition(3, fulfilled = true)
        val results = verifier.verifyConditions(listOf(c))

        assertFulfilled(true, results)
        assertEvaluated(results, c)
    }

    @Test
    fun timerReached_evaluated_isRestarted() = runTest {
        val a = condition(1, fulfilled = false)
        val timer = timerCondition(2, restartWhenReached = true, operator = OR)

        val results = verifier.verifyConditions(listOf(a, timer))

        assertFulfilled(true, results)
        assertEvaluated(results, a, timer)
        verify(mockProcessingState).setTimerStartToNow(timer)
    }

    @Test
    fun timerReached_skipped_isNotRestarted() = runTest {
        val a = condition(1, fulfilled = true)
        val timer = timerCondition(2, restartWhenReached = true, operator = OR)

        val results = verifier.verifyConditions(listOf(a, timer))

        assertFulfilled(true, results)
        assertEvaluated(results, a)
        verify(mockProcessingState, never()).getTimerEndMs(any())
        verify(mockProcessingState, never()).setTimerStartToNow(any())
    }

    @Test
    fun timerReached_skipped_isNotDisabled() = runTest {
        val a = condition(1, fulfilled = false)
        val timer = timerCondition(2, restartWhenReached = false, operator = AND)

        val results = verifier.verifyConditions(listOf(a, timer))

        assertFulfilled(false, results)
        assertEvaluated(results, a)
        verify(mockProcessingState, never()).setTimerToDisabled(any())
    }

    @Test
    fun broadcastReceived_clearWhenVerified_isConsumed() = runTest {
        val broadcast = newBroadcastCondition(1L, BROADCAST_ACTION, clearWhenVerified = true)
        whenever(mockProcessingState.consumeReceivedBroadcast(broadcast.id)).thenReturn(true, false)

        assertFulfilled(true, verifier.verifyConditions(listOf(broadcast)))
        assertFulfilled(false, verifier.verifyConditions(listOf(broadcast)))

        verify(mockProcessingState, never()).isBroadcastReceived(any())
    }

    @Test
    fun broadcastReceived_notClearedWhenVerified_isNotConsumed() = runTest {
        val broadcast = newBroadcastCondition(1L, BROADCAST_ACTION, clearWhenVerified = false)
        whenever(mockProcessingState.isBroadcastReceived(broadcast.id)).thenReturn(true)

        assertFulfilled(true, verifier.verifyConditions(listOf(broadcast)))
        assertFulfilled(true, verifier.verifyConditions(listOf(broadcast)))

        verify(mockProcessingState, never()).consumeReceivedBroadcast(any())
        verify(mockProcessingState, never()).clearReceivedBroadcast(any())
    }

    @Test
    fun broadcastReceived_expressionNotFulfilled_isConsumed() = runTest {
        val broadcast = newBroadcastCondition(1L, BROADCAST_ACTION, clearWhenVerified = true)
        val b = condition(2, fulfilled = false)
        whenever(mockProcessingState.consumeReceivedBroadcast(broadcast.id)).thenReturn(true)

        val results = verifier.verifyConditions(listOf(broadcast, b))

        assertFulfilled(false, results)
        assertEvaluated(results, broadcast, b)
        verify(mockProcessingState).consumeReceivedBroadcast(broadcast.id)
    }

    @Test
    fun broadcastReceived_skippedByAnd_isNotConsumed() = runTest {
        val a = condition(1, fulfilled = false)
        val broadcast = newBroadcastCondition(2L, BROADCAST_ACTION, clearWhenVerified = true)

        val results = verifier.verifyConditions(listOf(a, broadcast))

        assertFulfilled(false, results)
        assertEvaluated(results, a)
        verify(mockProcessingState, never()).consumeReceivedBroadcast(any())
    }

    @Test
    fun broadcastReceived_skippedByOr_isNotConsumed() = runTest {
        val a = condition(1, fulfilled = true)
        val broadcast = newBroadcastCondition(2L, BROADCAST_ACTION, clearWhenVerified = true, operator = OR)

        val results = verifier.verifyConditions(listOf(a, broadcast))

        assertFulfilled(true, results)
        assertEvaluated(results, a)
        verify(mockProcessingState, never()).consumeReceivedBroadcast(any())
    }

    @Test
    fun screenCondition_skipped_isNotDetected() = runTest {
        val a = condition(1, fulfilled = true)
        val image = imageCondition(2, operator = OR)

        val results = verifier.verifyConditions(listOf(a, image))

        assertFulfilled(true, results)
        assertEvaluated(results, a)
        verifyNoInteractions(mockImageDetector, mockScalingManager)
    }

    @Test
    fun numberCondition_shouldBeDetected_matchingNumber_fulfilled() = runTest {
        val number = numberCondition(1, shouldBeDetected = true)
        mockDetectedNumber(NUMBER_OPERAND + 1)

        assertFulfilled(true, verifier.verifyConditions(listOf(number)))
    }

    @Test
    fun numberCondition_shouldBeDetected_notMatchingNumber_notFulfilled() = runTest {
        val number = numberCondition(1, shouldBeDetected = true)
        mockDetectedNumber(NUMBER_OPERAND - 1)

        assertFulfilled(false, verifier.verifyConditions(listOf(number)))
    }

    @Test
    fun numberCondition_shouldBeDetected_noNumber_notFulfilled() = runTest {
        val number = numberCondition(1, shouldBeDetected = true)
        mockDetectedNumber(null)

        assertFulfilled(false, verifier.verifyConditions(listOf(number)))
    }

    @Test
    fun numberCondition_shouldNotBeDetected_matchingNumber_notFulfilled() = runTest {
        val number = numberCondition(1, shouldBeDetected = false)
        mockDetectedNumber(NUMBER_OPERAND + 1)

        assertFulfilled(false, verifier.verifyConditions(listOf(number)))
    }

    @Test
    fun numberCondition_shouldNotBeDetected_notMatchingNumber_fulfilled() = runTest {
        val number = numberCondition(1, shouldBeDetected = false)
        mockDetectedNumber(NUMBER_OPERAND - 1)

        assertFulfilled(true, verifier.verifyConditions(listOf(number)))
    }

    @Test
    fun numberCondition_shouldNotBeDetected_noNumber_fulfilled() = runTest {
        val number = numberCondition(1, shouldBeDetected = false)
        mockDetectedNumber(null)

        assertFulfilled(true, verifier.verifyConditions(listOf(number)))
    }

    @Test
    fun numberCondition_shouldNotBeDetected_invalidOperand_notFulfilled() = runTest {
        val number = numberCondition(
            id = 1,
            shouldBeDetected = false,
            counterValue = CounterOperationValue.Condition(
                target = null,
                positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
            ),
        )
        mockDetectedNumber(null)

        assertFulfilled(false, verifier.verifyConditions(listOf(number)))
    }

    @Test
    fun eventExpression_builtAtCreation_isReused() = runTest {
        // A AND B, with B replaced after the verifier creation: the expression built at creation still holds B
        val a = condition(1, fulfilled = true)
        val b = condition(2, fulfilled = false)
        val conditions = mutableListOf<Condition>(a, b)
        val cachingVerifier = newVerifierWithEvents(event(conditions))

        conditions[1] = condition(3, fulfilled = true)
        val results = cachingVerifier.verifyConditions(conditions)

        assertFulfilled(false, results)
        assertEvaluated(results, a, b)
    }

    @Test
    fun eventExpression_invalidAtCreation_staysNotFulfilled() = runTest {
        // (A AND B, the parenthesis is never closed. Fixing it after the verifier creation has no effect.
        val a = condition(1, fulfilled = true, open = 1)
        val b = condition(2, fulfilled = true)
        val conditions = mutableListOf<Condition>(a, b)
        val cachingVerifier = newVerifierWithEvents(event(conditions))

        conditions[0] = condition(1, fulfilled = true)
        val results = cachingVerifier.verifyConditions(conditions)

        assertFulfilled(false, results)
        assertEvaluated(results)
    }

    private fun event(conditions: List<Condition>): Event =
        Event(
            id = EVENT_ID,
            groupId = Identifier(databaseId = 1L),
            name = "Event",
            enabledOnStart = true,
            actions = emptyList(),
            conditions = conditions,
            executionFlow = EventExecutionFlow.CONTINUE,
            cooldownMs = 0,
            priority = 0,
        )

    private fun newVerifierWithEvents(vararg events: Event): ConditionsVerifier {
        whenever(mockProcessingState.getEvents()).thenReturn(events.toList())
        return ConditionsVerifier(
            state = mockProcessingState,
            imageDetector = mockImageDetector,
            scalingManager = mockScalingManager,
            bitmapSupplier = { _, _, _ -> null },
        )
    }
}

private val EVENT_ID = Identifier(databaseId = 100L)
private const val BROADCAST_ACTION = "com.test.ACTION"
private val NUMBER_DETECTION_AREA = Rect(0, 0, 100, 50)
private const val NUMBER_OPERAND = 42.0
