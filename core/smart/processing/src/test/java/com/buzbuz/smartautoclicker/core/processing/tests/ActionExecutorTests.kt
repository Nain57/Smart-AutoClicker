/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.processing.tests

import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Intent as AndroidIntent
import android.graphics.Point
import android.graphics.Rect
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.actions.AndroidActionExecutor
import com.buzbuz.smartautoclicker.core.common.actions.model.BuiltGesture
import com.buzbuz.smartautoclicker.core.common.actions.model.HeldPointer
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.processing.data.processor.actions.ActionExecutor
import com.buzbuz.smartautoclicker.core.processing.data.processor.ConditionsResults
import com.buzbuz.smartautoclicker.core.processing.data.processor.state.ProcessingState
import com.buzbuz.smartautoclicker.core.processing.utils.anyNotNull
import com.buzbuz.smartautoclicker.core.processing.domain.model.ProcessedConditionResult
import com.buzbuz.smartautoclicker.core.processing.utils.TestThirdPartyRepository

import kotlinx.coroutines.*
import kotlinx.coroutines.test.*

import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.mockito.Mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when` as mockWhen
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Test the [ActionExecutor] class. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ActionExecutorTests {

    private companion object {
        private val TEST_EVENT_ID = Identifier(databaseId = 42L)
        private const val TEST_NAME = "Action name"
        private const val TEST_DURATION = 25L
        private const val TEST_X1 = 12
        private const val TEST_Y1 = 88
        private const val TEST_OFFSET_X = 5
        private const val TEST_OFFSET_Y = -3
        private const val TEST_COUNTER_NAME = "counter"
        private val TEST_TOGGLE_ACTION_ID = Identifier(databaseId = 7L)
        private val TEST_TARGET_EVENT_ID = Identifier(databaseId = 100L)
        private val TEST_TARGET_GROUP_ID = Identifier(databaseId = 200L)

        fun getNewDefaultEvent(conditions: List<Condition> = emptyList(), actions: List<Action> = emptyList()) =
            Event(TEST_EVENT_ID, Identifier(databaseId = 12L), "Name", true, actions, conditions, executionFlow = EventExecutionFlow.BREAK_FRAME, cooldownMs = 0, priority = 0)

        fun getNewDefaultClickUserPos(id: Long, duration: Long = TEST_DURATION) =
            Click(Identifier(databaseId = id), TEST_EVENT_ID, TEST_NAME, 0, duration,
                Position.Coordinates(
                    CoordinatesValue.Literal(TEST_X1),
                    CoordinatesValue.Literal(TEST_Y1),
                ))
        fun getNewDefaultClickCondition(id: Long, conditionId: Long? = null) =
            Click(Identifier(databaseId = id), TEST_EVENT_ID, TEST_NAME, 1, TEST_DURATION,
                Position.Condition(
                    conditionId?.let { ConditionTarget.Specific(Identifier(databaseId = it)) }
                        ?: ConditionTarget.FirstDetected
                ))
        fun getNewDefaultPause(id: Long) =
            Pause(Identifier(databaseId = id), TEST_EVENT_ID, TEST_NAME, 3, TEST_DURATION)

        fun getNewDefaultCondition(id: Long) =
            ScreenCondition.Image(Identifier(databaseId = id), TEST_EVENT_ID, TEST_NAME, 0, true, 10, "path", Rect(), EXACT, null)
    }

    @Mock private lateinit var mockAndroidExecutor: AndroidActionExecutor
    @Mock private lateinit var mockProcessingState: ProcessingState

    private lateinit var actionExecutor: ActionExecutor

    /** A click is a single finger pressing and lifting, so it is built as one chain holding one gesture. */
    private fun BuiltGesture.toClickGesture(): GestureDescription {
        assertEquals("Click should be built as a single chain", 1, chains.size)
        assertEquals("Click chain should contains only one gesture", 1, chains.first().size)
        return chains.first().first()
    }

    private fun assertActionGesture(builtGesture: BuiltGesture) {
        val gesture = builtGesture.toClickGesture()

        assertEquals("Gesture should contains only one stroke", 1, gesture.strokeCount)
        gesture.getStroke(0).let { stroke ->
            assertEquals("Gesture duration is invalid", TEST_DURATION, stroke.duration)
            assertEquals("Gesture start time is invalid", 0, stroke.startTime)
        }
    }

    private fun assertClickPosition(builtGesture: BuiltGesture, expectedX: Int, expectedY: Int) {
        val point = shadowOf(builtGesture.toClickGesture().getStroke(0).path).points.first()
        assertEquals("Click x position is invalid", expectedX.toFloat(), point.x)
        assertEquals("Click y position is invalid", expectedY.toFloat(), point.y)
    }

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        Dispatchers.setMain(StandardTestDispatcher())

        actionExecutor = ActionExecutor(mockAndroidExecutor, mockProcessingState, TestThirdPartyRepository, randomize = false)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun noActions() = runTest {
        val event = getNewDefaultEvent()
        actionExecutor.executeActions(event, ConditionsResults())
        verify(mockAndroidExecutor, never()).dispatchBuiltGesture(anyNotNull())
    }

    @Test
    fun execute_intent_thirdPartyApps_broadcastWhateverIsBroadcast() = runTest {
        thirdPartyAppsTargets().forEach { target ->
            listOf(true, false).forEach { isBroadcast ->
                clearInvocations(mockAndroidExecutor)
                val intent = getNewThirdPartyAppIntent(target, "message").copy(isBroadcast = isBroadcast)

                actionExecutor.executeActions(getNewDefaultEvent(actions = listOf(intent)), ConditionsResults())

                val sentIntent = argumentCaptor<AndroidIntent>()
                verify(mockAndroidExecutor).sendBroadcast(sentIntent.capture())
                verify(mockAndroidExecutor, never()).startActivity(anyNotNull())
                assertEquals(
                    TestThirdPartyRepository.getSendingAction(target.app!!, "message"),
                    sentIntent.firstValue.action,
                )
                assertNull(sentIntent.firstValue.extras)
            }
        }
    }

    @Test
    fun execute_intent_thirdPartyApps_extras() = runTest {
        val intent = getNewThirdPartyAppIntent(thirdPartyAppsTargets().first(), "message").copy(
            extras = listOf(
                getNewIntentExtra(1, "string", "value"),
                getNewIntentExtra(2, "int", 42),
                getNewIntentExtra(3, "incomplete", null),
                getNewIntentExtra(4, null, "value"),
            ),
        )

        actionExecutor.executeActions(getNewDefaultEvent(actions = listOf(intent)), ConditionsResults())

        val sentIntent = argumentCaptor<AndroidIntent>()
        verify(mockAndroidExecutor).sendBroadcast(sentIntent.capture())
        assertEquals(setOf("string", "int"), sentIntent.firstValue.extras?.keySet())
        assertEquals("String:value", sentIntent.firstValue.getStringExtra("string"))
        assertEquals("Int:42", sentIntent.firstValue.getStringExtra("int"))
    }

    @Test
    fun execute_intent_thirdPartyApps_androidFieldsNotUsed() = runTest {
        val intent = getNewThirdPartyAppIntent(thirdPartyAppsTargets().first(), "message").copy(
            intentAction = "org.action",
            componentName = ComponentName("org.package", "org.package.Activity"),
            flags = 1,
        )

        actionExecutor.executeActions(getNewDefaultEvent(actions = listOf(intent)), ConditionsResults())

        val sentIntent = argumentCaptor<AndroidIntent>()
        verify(mockAndroidExecutor).sendBroadcast(sentIntent.capture())
        assertNotEquals("org.action", sentIntent.firstValue.action)
        assertNull(sentIntent.firstValue.component)
        assertEquals(0, sentIntent.firstValue.flags)
    }

    @Test
    fun execute_intent_thirdPartyApps_invalidMessage_notSent() = runTest {
        val intents = thirdPartyAppsTargets().flatMap { target ->
            listOf(
                getNewThirdPartyAppIntent(target, TestThirdPartyRepository.MESSAGE_INVALID_FOR_SENDING),
                getNewThirdPartyAppIntent(target, null),
            )
        }

        actionExecutor.executeActions(getNewDefaultEvent(actions = intents), ConditionsResults())

        verify(mockAndroidExecutor, never()).sendBroadcast(anyNotNull())
        verify(mockAndroidExecutor, never()).startActivity(anyNotNull())
    }

    @Test
    fun execute_intent_thirdPartyApps_messageInvalidForReception_sent() = runTest {
        val intent = getNewThirdPartyAppIntent(
            thirdPartyAppsTargets().first(),
            TestThirdPartyRepository.MESSAGE_INVALID_FOR_RECEPTION,
        )

        actionExecutor.executeActions(getNewDefaultEvent(actions = listOf(intent)), ConditionsResults())

        verify(mockAndroidExecutor).sendBroadcast(anyNotNull())
    }

    @Test
    fun execute_intent_raw_broadcast() = runTest {
        val intent = Intent(
            id = Identifier(databaseId = 1L),
            eventId = TEST_EVENT_ID,
            name = TEST_NAME,
            priority = 0,
            target = IntentTarget.RAW,
            isBroadcast = true,
            intentAction = "org.action",
            flags = 0,
        )

        actionExecutor.executeActions(getNewDefaultEvent(actions = listOf(intent)), ConditionsResults())

        verify(mockAndroidExecutor).sendBroadcast(anyNotNull())
        verify(mockAndroidExecutor, never()).startActivity(anyNotNull())
    }

    @Test
    fun execute_intent_startApp_activity() = runTest {
        val intent = Intent(
            id = Identifier(databaseId = 1L),
            eventId = TEST_EVENT_ID,
            name = TEST_NAME,
            priority = 0,
            target = IntentTarget.START_APP,
            isBroadcast = false,
            intentAction = "org.action",
            flags = 0,
        )

        actionExecutor.executeActions(getNewDefaultEvent(actions = listOf(intent)), ConditionsResults())

        verify(mockAndroidExecutor).startActivity(anyNotNull())
        verify(mockAndroidExecutor, never()).sendBroadcast(anyNotNull())
    }

    @Test
    fun execute_oneClick_notOnCondition() = runTest {
        val clickAction = getNewDefaultClickUserPos(1)
        val event = getNewDefaultEvent(actions = listOf(clickAction))

        actionExecutor.executeActions(event, ConditionsResults())

        val gestureCaptor = argumentCaptor<BuiltGesture>()
        verify(mockAndroidExecutor).dispatchBuiltGesture(gestureCaptor.capture())
        assertActionGesture(gestureCaptor.lastValue)
    }

    @Test
    fun execute_oneClick_notOnCondition_withOffset() = runTest {
        val clickAction = getNewDefaultClickUserPos(1).copy(
            offset = Position.Coordinates(
                CoordinatesValue.Literal(TEST_OFFSET_X),
                CoordinatesValue.Counter(TEST_COUNTER_NAME),
            ),
        )
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(TEST_OFFSET_Y.toDouble())
        val event = getNewDefaultEvent(actions = listOf(clickAction))

        actionExecutor.executeActions(event, ConditionsResults())

        val gestureCaptor = argumentCaptor<BuiltGesture>()
        verify(mockAndroidExecutor).dispatchBuiltGesture(gestureCaptor.capture())
        assertActionGesture(gestureCaptor.lastValue)
        assertClickPosition(gestureCaptor.lastValue, TEST_X1 + TEST_OFFSET_X, TEST_Y1 + TEST_OFFSET_Y)
    }

    @Test
    fun execute_oneClick_notOnCondition_withUnresolvableOffset() = runTest {
        val clickAction = getNewDefaultClickUserPos(1).copy(
            offset = Position.Coordinates(
                CoordinatesValue.Counter(TEST_COUNTER_NAME),
                CoordinatesValue.Literal(TEST_OFFSET_Y),
            ),
        )
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(null)
        val event = getNewDefaultEvent(actions = listOf(clickAction))

        actionExecutor.executeActions(event, ConditionsResults())

        val gestureCaptor = argumentCaptor<BuiltGesture>()
        verify(mockAndroidExecutor).dispatchBuiltGesture(gestureCaptor.capture())
        assertClickPosition(gestureCaptor.lastValue, TEST_X1, TEST_Y1 + TEST_OFFSET_Y)
    }

    @Test
    fun execute_oneClick_onCondition_withOffset() = runTest {
        val condition = getNewDefaultCondition(42L)
        val clickAction = getNewDefaultClickCondition(1, condition.id.databaseId).copy(
            offset = Position.Coordinates(
                CoordinatesValue.Literal(TEST_OFFSET_X),
                CoordinatesValue.Literal(TEST_OFFSET_Y),
            ),
        )
        val event = getNewDefaultEvent(conditions = listOf(condition), actions = listOf(clickAction))
        val results = ConditionsResults()
        results.addResult(
            conditionId = condition.id,
            result = ProcessedConditionResult.Screen(
                isFulfilled = true,
                haveBeenDetected = true,
                condition = condition,
                position = Point(15, 15),
                size = Point(10, 10),
                confidenceRate = 100.0
            )
        )

        actionExecutor.executeActions(event, results)

        val gestureCaptor = argumentCaptor<BuiltGesture>()
        verify(mockAndroidExecutor).dispatchBuiltGesture(gestureCaptor.capture())
        assertActionGesture(gestureCaptor.lastValue)
        assertClickPosition(gestureCaptor.lastValue, 15 + TEST_OFFSET_X, 15 + TEST_OFFSET_Y)
    }

    @Test
    fun execute_oneClick_onCondition_or() = runTest {
        val clickAction = getNewDefaultClickUserPos(1)

        val condition = getNewDefaultCondition(42L)
        val event = getNewDefaultEvent(
            conditions = listOf(condition),
            actions = listOf(clickAction),
        )

        val results = ConditionsResults()
        results.addResult(
            conditionId = condition.id,
            result = ProcessedConditionResult.Screen(
                isFulfilled = true,
                haveBeenDetected = true,
                condition = condition,
                position = Point(15, 15),
                size = Point(10, 10),
                confidenceRate = 100.0
            )
        )

        actionExecutor.executeActions(event, results)

        val gestureCaptor = argumentCaptor<BuiltGesture>()
        verify(mockAndroidExecutor).dispatchBuiltGesture(gestureCaptor.capture())
        assertActionGesture(gestureCaptor.lastValue)
    }

    @Test
    fun execute_oneClick_onCondition_and() = runTest {
        val conditionValid = getNewDefaultCondition(42L)
        val conditionOther = getNewDefaultCondition(75L)
        val clickAction = getNewDefaultClickCondition(1, conditionValid.id.databaseId)

        val event = getNewDefaultEvent(
            conditions = listOf(conditionValid, conditionOther),
            actions = listOf(clickAction),
        )
        val results = ConditionsResults()
        results.addResult(
            conditionId = conditionValid.id,
            result = ProcessedConditionResult.Screen(
                isFulfilled = true,
                haveBeenDetected = true,
                condition = conditionValid,
                position = Point(15, 15),
                size = Point(10, 10),
                confidenceRate = 100.0
            )
        )
        results.addResult(
            conditionId = conditionOther.id,
            result = ProcessedConditionResult.Screen(
                isFulfilled = true,
                haveBeenDetected = false,
                condition = conditionOther,
                position = Point(45, 45),
                size = Point(10, 10),
                confidenceRate = 98.0
            )
        )

        actionExecutor.executeActions(event, results)

        val gestureCaptor = argumentCaptor<BuiltGesture>()
        verify(mockAndroidExecutor).dispatchBuiltGesture(gestureCaptor.capture())
        assertActionGesture(gestureCaptor.lastValue)
    }

    @Test
    fun execute_clickOnConditionNotEvaluated_skipsOnlyThatClick() = runTest {
        val conditionEvaluated = getNewDefaultCondition(42L)
        val conditionSkipped = getNewDefaultCondition(75L)
        val skippedClick = getNewDefaultClickCondition(1, conditionSkipped.id.databaseId)
        val otherClick = getNewDefaultClickUserPos(2)
        val event = getNewDefaultEvent(
            conditions = listOf(conditionEvaluated, conditionSkipped),
            actions = listOf(skippedClick, otherClick),
        )
        val results = getConditionsResultsWithDetection(conditionEvaluated, detected = true)

        actionExecutor.executeActions(event, results)

        val gestureCaptor = argumentCaptor<BuiltGesture>()
        verify(mockAndroidExecutor, times(1)).dispatchBuiltGesture(gestureCaptor.capture())
        assertClickPosition(gestureCaptor.lastValue, TEST_X1, TEST_Y1)
    }

    @Test
    fun execute_clickOnConditionNotDetected_skipsOnlyThatClick() = runTest {
        val condition = getNewDefaultCondition(42L)
        val skippedClick = getNewDefaultClickCondition(1, condition.id.databaseId)
        val otherClick = getNewDefaultClickUserPos(2)
        val event = getNewDefaultEvent(conditions = listOf(condition), actions = listOf(skippedClick, otherClick))
        val results = getConditionsResultsWithDetection(condition, detected = false)

        actionExecutor.executeActions(event, results)

        val gestureCaptor = argumentCaptor<BuiltGesture>()
        verify(mockAndroidExecutor, times(1)).dispatchBuiltGesture(gestureCaptor.capture())
        assertClickPosition(gestureCaptor.lastValue, TEST_X1, TEST_Y1)
    }

    @Test
    fun execute_onePause() = runTest {
        val pause = getNewDefaultPause(1)

        // Execute the pause. As the handler is waiting to the finish the pause, we should stays in EXECUTING
        actionExecutor.executeActions(
            event = getNewDefaultEvent(actions = listOf(pause)),
            results = ConditionsResults(),
        )

        // Only a pause, there should be no gestures
        verify(mockAndroidExecutor, never()).dispatchBuiltGesture(anyNotNull())
    }

    @Test
    fun execute_mixed() = runTest {
        val click = getNewDefaultClickUserPos(1)
        val pause = getNewDefaultPause(2)
        val otherClick = getNewDefaultClickUserPos(3)
        val gestureCaptor = argumentCaptor<BuiltGesture>()

        // Execute the actions.
        actionExecutor.executeActions(
            event = getNewDefaultEvent(actions = listOf(click, pause, otherClick)),
            results = ConditionsResults(),
        )

        // Verify the gestures executions
        verify(mockAndroidExecutor, times(2)).dispatchBuiltGesture(gestureCaptor.capture())
        assertActionGesture(gestureCaptor.firstValue)
        assertActionGesture(gestureCaptor.lastValue)
    }

    @Test
    fun execute_click_delay() = runTest {
        val executionDurationMs = 10L
        var isCompleted = false
        mockWhen(mockAndroidExecutor.dispatchBuiltGesture(anyNotNull())).doAnswer {
            runBlocking {
                // The execution is set to 10ms, but we simulate an input lag for a worst case scenario
                delay(executionDurationMs * 10)
                isCompleted = true
            }
        }

        launch(Dispatchers.IO) {
            actionExecutor.executeActions(
                event = getNewDefaultEvent(actions = listOf(getNewDefaultClickUserPos(1, executionDurationMs))),
                results = ConditionsResults(),
            )

            assertTrue("Action execution have not completed yet", isCompleted)
        }.join()
    }

    @Test
    fun checkHeldFinger_nothingHeld_returnsFalseWithoutChecking() = runTest {
        mockWhen(mockAndroidExecutor.getHeldPointer()).thenReturn(null)

        assertFalse(actionExecutor.checkHeldFinger())
        verify(mockAndroidExecutor, never()).checkHeldPointer()
    }

    @Test
    fun checkHeldFinger_pointerStillHeld_returnsTrue() = runTest {
        mockWhen(mockAndroidExecutor.getHeldPointer()).thenReturn(mock<HeldPointer>())
        mockWhen(mockAndroidExecutor.checkHeldPointer()).thenReturn(true)

        assertTrue(actionExecutor.checkHeldFinger())
        verify(mockAndroidExecutor).checkHeldPointer()
    }

    @Test
    fun checkHeldFinger_pointerLifted_returnsFalse() = runTest {
        mockWhen(mockAndroidExecutor.getHeldPointer()).thenReturn(mock<HeldPointer>())
        mockWhen(mockAndroidExecutor.checkHeldPointer()).thenReturn(false)

        assertFalse(actionExecutor.checkHeldFinger())
        verify(mockAndroidExecutor).checkHeldPointer()
    }

    @Test
    fun execute_click_pointerLiftedByUser_newGestureDoesNotContinueIt() = runTest {
        var heldPointer: HeldPointer? = mock<HeldPointer>()
        mockWhen(mockAndroidExecutor.getHeldPointer()).doAnswer { heldPointer }
        mockWhen(mockAndroidExecutor.checkHeldPointer()).doAnswer { heldPointer = null; false }

        actionExecutor.executeActions(getNewDefaultEvent(actions = listOf(getNewDefaultClickUserPos(1))), ConditionsResults())

        val gestureCaptor = argumentCaptor<BuiltGesture>()
        verify(mockAndroidExecutor).checkHeldPointer()
        verify(mockAndroidExecutor).dispatchBuiltGesture(gestureCaptor.capture())
        assertActionGesture(gestureCaptor.lastValue)
    }

    @Test
    fun execute_click_nothingHeld_pointerNotChecked() = runTest {
        actionExecutor.executeActions(getNewDefaultEvent(actions = listOf(getNewDefaultClickUserPos(1))), ConditionsResults())

        verify(mockAndroidExecutor, never()).checkHeldPointer()
    }

    @Test
    fun releaseHeldFinger_pointerStillHeld_isReleased() = runTest {
        mockWhen(mockAndroidExecutor.getHeldPointer()).thenReturn(mock<HeldPointer>())
        mockWhen(mockAndroidExecutor.checkHeldPointer()).thenReturn(true)

        actionExecutor.releaseHeldFinger()

        verify(mockAndroidExecutor).releaseHeldPointer()
    }

    @Test
    fun releaseHeldFinger_pointerLiftedByUser_nothingReleased() = runTest {
        mockWhen(mockAndroidExecutor.getHeldPointer()).thenReturn(mock<HeldPointer>())
        mockWhen(mockAndroidExecutor.checkHeldPointer()).thenReturn(false)

        actionExecutor.releaseHeldFinger()

        verify(mockAndroidExecutor, never()).releaseHeldPointer()
    }

    @Test
    fun onScenarioLoopFinished_workaroundDisabled_nothingDispatched() = runTest {
        actionExecutor.onScenarioLoopFinished()

        verify(mockAndroidExecutor, never()).dispatchPixelWorkaroundGestureIfNeeded()
    }

    @Test
    fun onScenarioLoopFinished_workaroundEnabled_workaroundDispatched() = runTest {
        actionExecutor = ActionExecutor(
            mockAndroidExecutor,
            mockProcessingState,
            TestThirdPartyRepository,
            randomize = false,
            unblockWorkaroundEnabled = true,
        )

        actionExecutor.onScenarioLoopFinished()

        verify(mockAndroidExecutor).dispatchPixelWorkaroundGestureIfNeeded()
    }

    @Test
    fun onScenarioLoopFinished_workaroundEnabled_pointerHeld_nothingDispatched() = runTest {
        actionExecutor = ActionExecutor(
            mockAndroidExecutor,
            mockProcessingState,
            TestThirdPartyRepository,
            randomize = false,
            unblockWorkaroundEnabled = true,
        )
        mockWhen(mockAndroidExecutor.getHeldPointer()).thenReturn(mock<HeldPointer>())

        actionExecutor.onScenarioLoopFinished()

        // The workaround gesture continues nothing, dispatching it would cancel the held pointer
        verify(mockAndroidExecutor, never()).dispatchPixelWorkaroundGestureIfNeeded()
    }

    private fun thirdPartyAppsTargets(): List<IntentTarget> =
        IntentTarget.entries.filter { it.app != null }

    private fun getNewThirdPartyAppIntent(target: IntentTarget, message: String?) = Intent(
        id = Identifier(databaseId = 1L),
        eventId = TEST_EVENT_ID,
        name = TEST_NAME,
        priority = 0,
        target = target,
        isBroadcast = false,
        appMessage = message,
    )

    private fun getNewIntentExtra(id: Long, key: String?, value: Any?): IntentExtra<out Any> = IntentExtra(
        id = Identifier(databaseId = id),
        actionId = Identifier(databaseId = 1L),
        key = key,
        value = value,
    )

    private fun getNewToggleEvent(
        toggleAll: Boolean = false,
        toggleAllType: ToggleEvent.ToggleType? = null,
        eventToggles: List<EventToggle> = emptyList(),
    ) = ToggleEvent(
        id = TEST_TOGGLE_ACTION_ID,
        eventId = TEST_EVENT_ID,
        name = TEST_NAME,
        priority = 0,
        toggleAll = toggleAll,
        toggleAllType = toggleAllType,
        eventToggles = eventToggles,
    )

    private fun getNewEventToggle(
        id: Long,
        target: ToggleTarget,
        targetId: Identifier?,
        type: ToggleEvent.ToggleType,
    ) = EventToggle(
        id = Identifier(databaseId = id),
        actionId = TEST_TOGGLE_ACTION_ID,
        toggleTarget = target,
        toggleTargetId = targetId,
        toggleType = type,
    )

    private suspend fun executeToggleEvent(toggleEvent: ToggleEvent) =
        actionExecutor.executeActions(getNewDefaultEvent(actions = listOf(toggleEvent)), ConditionsResults())

    @Test
    fun execute_toggleEvent_toggleAll_enable() = runTest {
        executeToggleEvent(getNewToggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.ENABLE))

        verify(mockProcessingState).enableAll()
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_toggleAll_disable() = runTest {
        executeToggleEvent(getNewToggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.DISABLE))

        verify(mockProcessingState).disableAll()
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_toggleAll_toggle() = runTest {
        executeToggleEvent(getNewToggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.TOGGLE))

        verify(mockProcessingState).toggleAll()
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_toggleAll_nullType_nothingToggled() = runTest {
        executeToggleEvent(getNewToggleEvent(toggleAll = true, toggleAllType = null))

        verifyNoInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_toggleAll_eventTogglesIgnored() = runTest {
        executeToggleEvent(
            getNewToggleEvent(
                toggleAll = true,
                toggleAllType = ToggleEvent.ToggleType.ENABLE,
                eventToggles = listOf(
                    getNewEventToggle(1L, ToggleTarget.EVENT, TEST_TARGET_EVENT_ID, ToggleEvent.ToggleType.DISABLE),
                    getNewEventToggle(2L, ToggleTarget.EVENT_GROUP, TEST_TARGET_GROUP_ID, ToggleEvent.ToggleType.DISABLE),
                ),
            )
        )

        verify(mockProcessingState).enableAll()
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_eventTarget_enable() = runTest {
        executeToggleEvent(getNewToggleEvent(eventToggles = listOf(
            getNewEventToggle(1L, ToggleTarget.EVENT, TEST_TARGET_EVENT_ID, ToggleEvent.ToggleType.ENABLE),
        )))

        verify(mockProcessingState).enableEvent(TEST_TARGET_EVENT_ID)
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_eventTarget_disable() = runTest {
        executeToggleEvent(getNewToggleEvent(eventToggles = listOf(
            getNewEventToggle(1L, ToggleTarget.EVENT, TEST_TARGET_EVENT_ID, ToggleEvent.ToggleType.DISABLE),
        )))

        verify(mockProcessingState).disableEvent(TEST_TARGET_EVENT_ID)
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_eventTarget_toggle() = runTest {
        executeToggleEvent(getNewToggleEvent(eventToggles = listOf(
            getNewEventToggle(1L, ToggleTarget.EVENT, TEST_TARGET_EVENT_ID, ToggleEvent.ToggleType.TOGGLE),
        )))

        verify(mockProcessingState).toggleEvent(TEST_TARGET_EVENT_ID)
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_groupTarget_enable() = runTest {
        executeToggleEvent(getNewToggleEvent(eventToggles = listOf(
            getNewEventToggle(1L, ToggleTarget.EVENT_GROUP, TEST_TARGET_GROUP_ID, ToggleEvent.ToggleType.ENABLE),
        )))

        verify(mockProcessingState).enableGroup(TEST_TARGET_GROUP_ID)
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_groupTarget_disable() = runTest {
        executeToggleEvent(getNewToggleEvent(eventToggles = listOf(
            getNewEventToggle(1L, ToggleTarget.EVENT_GROUP, TEST_TARGET_GROUP_ID, ToggleEvent.ToggleType.DISABLE),
        )))

        verify(mockProcessingState).disableGroup(TEST_TARGET_GROUP_ID)
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_groupTarget_toggle() = runTest {
        executeToggleEvent(getNewToggleEvent(eventToggles = listOf(
            getNewEventToggle(1L, ToggleTarget.EVENT_GROUP, TEST_TARGET_GROUP_ID, ToggleEvent.ToggleType.TOGGLE),
        )))

        verify(mockProcessingState).toggleGroup(TEST_TARGET_GROUP_ID)
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_mixedTargets_allAppliedInOrder() = runTest {
        executeToggleEvent(getNewToggleEvent(eventToggles = listOf(
            getNewEventToggle(1L, ToggleTarget.EVENT, TEST_TARGET_EVENT_ID, ToggleEvent.ToggleType.DISABLE),
            getNewEventToggle(2L, ToggleTarget.EVENT_GROUP, TEST_TARGET_GROUP_ID, ToggleEvent.ToggleType.ENABLE),
            getNewEventToggle(3L, ToggleTarget.EVENT, TEST_TARGET_EVENT_ID, ToggleEvent.ToggleType.ENABLE),
        )))

        inOrder(mockProcessingState) {
            verify(mockProcessingState).disableEvent(TEST_TARGET_EVENT_ID)
            verify(mockProcessingState).enableGroup(TEST_TARGET_GROUP_ID)
            verify(mockProcessingState).enableEvent(TEST_TARGET_EVENT_ID)
        }
        verifyNoMoreInteractions(mockProcessingState)
    }

    @Test
    fun execute_toggleEvent_nullTargetId_skippedAndOthersApplied() = runTest {
        executeToggleEvent(getNewToggleEvent(eventToggles = listOf(
            getNewEventToggle(1L, ToggleTarget.EVENT, null, ToggleEvent.ToggleType.ENABLE),
            getNewEventToggle(2L, ToggleTarget.EVENT_GROUP, null, ToggleEvent.ToggleType.ENABLE),
            getNewEventToggle(3L, ToggleTarget.EVENT_GROUP, TEST_TARGET_GROUP_ID, ToggleEvent.ToggleType.DISABLE),
        )))

        verify(mockProcessingState).disableGroup(TEST_TARGET_GROUP_ID)
        verifyNoMoreInteractions(mockProcessingState)
    }

    private fun getNewChangeCounterOnCondition(
        conditionId: Identifier,
        positionType: CounterOperationValue.Condition.PositionType,
        operation: ChangeCounter.OperationType = ChangeCounter.OperationType.SET,
    ) = getNewChangeCounterOnCondition(ConditionTarget.Specific(conditionId), positionType, operation)

    private fun getNewChangeCounterOnCondition(
        target: ConditionTarget,
        positionType: CounterOperationValue.Condition.PositionType,
        operation: ChangeCounter.OperationType = ChangeCounter.OperationType.SET,
    ) = ChangeCounter(
        id = Identifier(databaseId = 1L),
        eventId = TEST_EVENT_ID,
        name = TEST_NAME,
        priority = 0,
        counterName = TEST_COUNTER_NAME,
        operation = operation,
        operationValue = CounterOperationValue.Condition(target, positionType),
    )

    private fun ConditionsResults.addScreenResult(condition: ScreenCondition, detected: Boolean, x: Int = 100) =
        addResult(
            conditionId = condition.id,
            result = ProcessedConditionResult.Screen(
                isFulfilled = detected == condition.shouldBeDetected,
                haveBeenDetected = detected,
                condition = condition,
                position = if (detected) Point(x, 200) else null,
                size = if (detected) Point(40, 60) else null,
                confidenceRate = 100.0,
            ),
        )

    private fun getConditionsResultsWithDetection(condition: ScreenCondition, detected: Boolean) =
        ConditionsResults().apply {
            addResult(
                conditionId = condition.id,
                result = ProcessedConditionResult.Screen(
                    isFulfilled = detected,
                    haveBeenDetected = detected,
                    condition = condition,
                    position = if (detected) Point(100, 200) else null,
                    size = if (detected) Point(40, 60) else null,
                    confidenceRate = 100.0,
                ),
            )
        }

    @Test
    fun execute_changeCounter_conditionValue_allPositionTypes() = runTest {
        val condition = getNewDefaultCondition(42L)
        val results = getConditionsResultsWithDetection(condition, detected = true)
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(0.0)

        mapOf(
            CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X to 100.0,
            CounterOperationValue.Condition.PositionType.CONDITION_CENTER_Y to 200.0,
            CounterOperationValue.Condition.PositionType.CONDITION_LEFT to 80.0,
            CounterOperationValue.Condition.PositionType.CONDITION_RIGHT to 120.0,
            CounterOperationValue.Condition.PositionType.CONDITION_TOP to 170.0,
            CounterOperationValue.Condition.PositionType.CONDITION_BOTTOM to 230.0,
        ).forEach { (positionType, expectedValue) ->
            val event = getNewDefaultEvent(
                conditions = listOf(condition),
                actions = listOf(getNewChangeCounterOnCondition(condition.id, positionType)),
            )

            actionExecutor.executeActions(event, results)

            verify(mockProcessingState).setCounterValue(TEST_COUNTER_NAME, expectedValue)
        }
    }

    @Test
    fun execute_changeCounter_conditionValue_add() = runTest {
        val condition = getNewDefaultCondition(42L)
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(5.0)
        val event = getNewDefaultEvent(
            conditions = listOf(condition),
            actions = listOf(
                getNewChangeCounterOnCondition(
                    conditionId = condition.id,
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                    operation = ChangeCounter.OperationType.ADD,
                ),
            ),
        )

        actionExecutor.executeActions(event, getConditionsResultsWithDetection(condition, detected = true))

        verify(mockProcessingState).setCounterValue(TEST_COUNTER_NAME, 105.0)
    }

    @Test
    fun execute_changeCounter_conditionValue_notDetected_counterUnchanged() = runTest {
        val conditionNotDetected = getNewDefaultCondition(42L)
        val conditionDetected = getNewDefaultCondition(75L)
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(5.0)
        val event = getNewDefaultEvent(
            conditions = listOf(conditionNotDetected, conditionDetected),
            actions = listOf(
                getNewChangeCounterOnCondition(
                    conditionId = conditionNotDetected.id,
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                ),
            ),
        )
        val results = getConditionsResultsWithDetection(conditionNotDetected, detected = false)
        results.addResult(
            conditionId = conditionDetected.id,
            result = ProcessedConditionResult.Screen(
                isFulfilled = true,
                haveBeenDetected = true,
                condition = conditionDetected,
                position = Point(15, 15),
                size = Point(10, 10),
                confidenceRate = 100.0,
            ),
        )

        actionExecutor.executeActions(event, results)

        verify(mockProcessingState, never()).setCounterValue(any(), any())
    }

    @Test
    fun execute_changeCounter_conditionValue_notProcessed_counterUnchanged() = runTest {
        val condition = getNewDefaultCondition(42L)
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(5.0)
        val event = getNewDefaultEvent(
            conditions = listOf(condition),
            actions = listOf(
                getNewChangeCounterOnCondition(
                    conditionId = condition.id,
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                ),
            ),
        )

        actionExecutor.executeActions(event, ConditionsResults())

        verify(mockProcessingState, never()).setCounterValue(any(), any())
    }

    @Test
    fun execute_changeCounter_firstDetected_firstDetectedConditionInListOrder() = runTest {
        val notDetected = getNewDefaultCondition(10L)
        val firstDetected = getNewDefaultCondition(20L)
        val secondDetected = getNewDefaultCondition(30L)
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(0.0)
        val results = ConditionsResults().apply {
            addScreenResult(secondDetected, detected = true, x = 500)
            addScreenResult(notDetected, detected = false)
            addScreenResult(firstDetected, detected = true, x = 300)
        }
        val event = getNewDefaultEvent(
            conditions = listOf(notDetected, firstDetected, secondDetected),
            actions = listOf(
                getNewChangeCounterOnCondition(
                    target = ConditionTarget.FirstDetected,
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                ),
            ),
        )

        actionExecutor.executeActions(event, results)

        verify(mockProcessingState).setCounterValue(TEST_COUNTER_NAME, 300.0)
    }

    @Test
    fun execute_changeCounter_firstDetected_skipsNonTargetableConditions() = runTest {
        val trigger = TriggerCondition.OnTimerReached(
            Identifier(databaseId = 5L), TEST_EVENT_ID, TEST_NAME, 0, durationMs = 10L, restartWhenReached = false,
        )
        val notToBeDetected = getNewDefaultCondition(10L).copy(shouldBeDetected = false)
        val detected = getNewDefaultCondition(20L)
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(0.0)
        val results = ConditionsResults().apply {
            addScreenResult(notToBeDetected, detected = true, x = 700)
            addScreenResult(detected, detected = true, x = 300)
        }
        val event = getNewDefaultEvent(
            conditions = listOf(trigger, notToBeDetected, detected),
            actions = listOf(
                getNewChangeCounterOnCondition(
                    target = ConditionTarget.FirstDetected,
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                ),
            ),
        )

        actionExecutor.executeActions(event, results)

        verify(mockProcessingState).setCounterValue(TEST_COUNTER_NAME, 300.0)
    }

    @Test
    fun execute_changeCounter_firstDetected_noneDetected_counterUnchanged() = runTest {
        val condition1 = getNewDefaultCondition(10L)
        val condition2 = getNewDefaultCondition(20L)
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(5.0)
        val results = ConditionsResults().apply {
            addScreenResult(condition1, detected = false)
            addScreenResult(condition2, detected = false)
        }
        val event = getNewDefaultEvent(
            conditions = listOf(condition1, condition2),
            actions = listOf(
                getNewChangeCounterOnCondition(
                    target = ConditionTarget.FirstDetected,
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                ),
            ),
        )

        actionExecutor.executeActions(event, results)

        verify(mockProcessingState, never()).setCounterValue(any(), any())
    }

    @Test
    fun execute_changeCounter_specific_notToBeDetectedCondition_counterUnchanged() = runTest {
        val notToBeDetected = getNewDefaultCondition(10L).copy(shouldBeDetected = false)
        mockWhen(mockProcessingState.getCounterValue(TEST_COUNTER_NAME)).thenReturn(5.0)
        val results = ConditionsResults().apply { addScreenResult(notToBeDetected, detected = true) }
        val event = getNewDefaultEvent(
            conditions = listOf(notToBeDetected),
            actions = listOf(
                getNewChangeCounterOnCondition(
                    conditionId = notToBeDetected.id,
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                ),
            ),
        )

        actionExecutor.executeActions(event, results)

        verify(mockProcessingState, never()).setCounterValue(any(), any())
    }
}
