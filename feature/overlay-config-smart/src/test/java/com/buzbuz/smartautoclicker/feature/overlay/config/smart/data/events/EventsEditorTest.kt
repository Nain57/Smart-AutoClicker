/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.events

import android.graphics.Rect
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.isConditionExpressionValid
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testEvent

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EventsEditorTest {

    private val scenarioFlow = MutableStateFlow<Scenario?>(scenario())
    private val deletedEvents = mutableListOf<Event>()

    private lateinit var editor: EventsEditor

    @Before
    fun setUp() {
        editor = EventsEditor(
            onDeleteEvent = { deletedEvents.add(it) },
            parentItem = scenarioFlow,
        )
    }

    // --- Sub editors lifecycle ---

    @Test
    fun `startItemEdition starts conditions and actions editors with event children`() {
        val condition = condition(1)
        val action = pause(1)
        val event = event(1, conditions = listOf(condition), actions = listOf(action))
        editor.startEdition(listOf(event))

        editor.startItemEdition(event)

        assertEquals(event, editor.editedItem.value)
        assertEquals(listOf(condition), editor.conditionsEditor.editedList.value)
        assertEquals(listOf(action), editor.actionsEditor.editedList.value)
    }

    @Test
    fun `stopItemEdition stops conditions and actions editors`() {
        val event = event(1, conditions = listOf(condition(1)), actions = listOf(pause(1)))
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.stopItemEdition()

        assertNull(editor.editedItem.value)
        assertNull(editor.conditionsEditor.editedList.value)
        assertNull(editor.actionsEditor.editedList.value)
        assertEquals(listOf(event), editor.editedList.value)
    }

    @Test
    fun `empty event list can be saved`() = runTest {
        editor.startEdition(emptyList())

        assertTrue(editor.listState.first().canBeSaved)
    }

    @Test
    fun `updateList normalizes event priorities`() {
        editor.startEdition(emptyList())

        editor.updateList(listOf(event(1, priority = 5), event(2, priority = 2)))

        assertEquals(listOf(0, 1), editor.editedList.value?.map { it.priority })
    }

    @Test
    fun `updateList normalizes event priorities per group`() {
        editor.startEdition(emptyList())

        editor.updateList(listOf(
            event(1, priority = 5),
            event(2, priority = 3, groupId = OTHER_GROUP_ID),
            event(3, priority = 2),
            event(4, priority = 7, groupId = OTHER_GROUP_ID),
        ))

        assertEquals(listOf(0, 0, 1, 1), editor.editedList.value?.map { it.priority })
    }

    // --- Groups ---

    @Test
    fun `getGroupEvents returns only the events of the group`() {
        val event1 = event(1)
        val event2 = event(2, groupId = OTHER_GROUP_ID)
        editor.startEdition(listOf(event1, event2))

        assertEquals(listOf(event2), editor.getGroupEvents(OTHER_GROUP_ID))
    }

    @Test
    fun `setGroupEvents replaces the group events and keeps the other groups`() {
        val event1 = event(1)
        val event2 = event(2, groupId = OTHER_GROUP_ID)
        val event3 = event(3)
        editor.startEdition(listOf(event1, event2))

        editor.setGroupEvents(GROUP_ID, listOf(event3))

        assertEquals(listOf(event2, event3), editor.editedList.value)
    }

    @Test
    fun `setGroupEvents removes the toggles targeting the removed events`() {
        val removed = event(1)
        val other = event(2, groupId = OTHER_GROUP_ID, actions = listOf(toggleEvent(1, listOf(removed.id))))
        editor.startEdition(listOf(removed, other))

        editor.setGroupEvents(GROUP_ID, emptyList())

        val toggle = editor.editedList.value?.single()?.actions?.single() as ToggleEvent
        assertTrue(toggle.eventToggles.isEmpty())
    }

    @Test
    fun `setGroupEvents keeps the toggles targeting a group with the same id as a removed event`() {
        val removed = event(GROUP_ID.databaseId)
        val groupToggle = toggleEvent(1, listOf(GROUP_ID), ToggleTarget.EVENT_GROUP)
        val other = event(2, groupId = OTHER_GROUP_ID, actions = listOf(groupToggle))
        editor.startEdition(listOf(removed, other))

        editor.setGroupEvents(GROUP_ID, emptyList())

        assertEquals(listOf(other), editor.editedList.value)
    }

    // --- Delete group events ---

    @Test
    fun `deleteGroupEvents removes the group events and the toggles targeting them or the group`() {
        val removed = event(1)
        val kept = event(2, groupId = OTHER_GROUP_ID)
        val eventToggles = toggleEvent(3, listOf(removed.id, kept.id))
        val groupToggles = toggleEvent(4, listOf(GROUP_ID, OTHER_GROUP_ID), ToggleTarget.EVENT_GROUP)
        val other = event(3, groupId = OTHER_GROUP_ID, actions = listOf(eventToggles, groupToggles))
        editor.startEdition(listOf(removed, kept, other))

        editor.deleteGroupEvents(GROUP_ID)

        val actions = editor.editedList.value!!.single { it.id == other.id }.actions.map { it as ToggleEvent }
        assertEquals(listOf(kept.id), actions[0].eventToggles.map { it.toggleTargetId })
        assertEquals(listOf(OTHER_GROUP_ID), actions[1].eventToggles.map { it.toggleTargetId })
        assertEquals(listOf(kept.id, other.id), editor.editedList.value!!.map { it.id })
    }

    @Test
    fun `deleteGroupEvents keeps the toggles targeting an event with the same id as the group`() {
        val sameIdEvent = event(GROUP_ID.databaseId, groupId = OTHER_GROUP_ID)
        val other = event(
            id = 2,
            groupId = OTHER_GROUP_ID,
            actions = listOf(toggleEvent(1, listOf(sameIdEvent.id))),
            priority = 1,
        )
        editor.startEdition(listOf(sameIdEvent, other))

        editor.deleteGroupEvents(GROUP_ID)

        assertEquals(listOf(sameIdEvent, other), editor.editedList.value)
    }

    @Test
    fun `deleteGroupEvents does nothing when edition is not started`() {
        editor.deleteGroupEvents(GROUP_ID)

        assertNull(editor.editedList.value)
    }

    // --- Move to group ---

    @Test
    fun `moveEventsToGroup moves the events after the target group events`() {
        val moved1 = event(1, priority = 0)
        val kept = event(2, priority = 1)
        val moved2 = event(3, priority = 2)
        val target = event(4, groupId = OTHER_GROUP_ID, priority = 0)
        editor.startEdition(listOf(moved1, kept, moved2, target))

        editor.moveEventsToGroup(setOf(moved1.id, moved2.id), OTHER_GROUP_ID)

        val events = editor.editedList.value!!
        assertEquals(listOf(kept.id), events.filter { it.groupId == GROUP_ID }.map { it.id })
        assertEquals(0, events.single { it.id == kept.id }.priority)
        assertEquals(
            listOf(target.id to 0, moved1.id to 1, moved2.id to 2),
            events.filter { it.groupId == OTHER_GROUP_ID }.map { it.id to it.priority },
        )
    }

    @Test
    fun `moveEventsToGroup keeps the toggles targeting the moved events`() {
        val moved = event(1)
        val other = event(2, groupId = OTHER_GROUP_ID, actions = listOf(toggleEvent(1, listOf(moved.id))))
        editor.startEdition(listOf(moved, other))

        editor.moveEventsToGroup(setOf(moved.id), OTHER_GROUP_ID)

        val toggle = editor.editedList.value?.single { it.id == other.id }?.actions?.single() as ToggleEvent
        assertEquals(listOf(moved.id), toggle.eventToggles.map { it.toggleTargetId })
    }

    // --- Delete ---

    @Test
    fun `deleteEditedItem notifies onDeleteEvent then removes event from list`() {
        val event1 = event(1)
        val event2 = event(2)
        editor.startEdition(listOf(event1, event2))
        editor.startItemEdition(event1)

        editor.deleteEditedItem()

        assertEquals(listOf(event1), deletedEvents)
        assertEquals(listOf(event2), editor.editedList.value)
        assertFalse(editor.isItemEditionStarted())
    }

    @Test
    fun `deleteEditedItem without edited event does nothing`() {
        val events = listOf(event(1))
        editor.startEdition(events)

        editor.deleteEditedItem()

        assertTrue(deletedEvents.isEmpty())
        assertEquals(events, editor.editedList.value)
    }

    // --- Actions editor propagation ---

    @Test
    fun `upsert in actions editor updates edited event actions`() {
        val event = event(1, conditions = listOf(condition(1)))
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)
        val action = pause(1)

        editor.actionsEditor.startItemEdition(action)
        editor.actionsEditor.upsertEditedItem()

        assertEquals(event.copy(actions = listOf(action)), editor.editedItem.value)
        assertEquals(listOf(event), editor.editedList.value)
    }

    // --- Conditions editor propagation ---

    @Test
    fun `upsert in conditions editor updates edited event conditions`() {
        val event = event(1, actions = listOf(pause(1)))
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)
        val condition = condition(1)

        editor.conditionsEditor.startItemEdition(condition)
        editor.conditionsEditor.upsertEditedItem()

        assertEquals(event.copy(conditions = listOf(condition)), editor.editedItem.value)
    }

    @Test
    fun `screen and trigger conditions can be mixed in the edited event`() {
        val screenCondition = condition(1)
        val triggerCondition = triggerCondition(2)
        val event = event(1, conditions = listOf(screenCondition))
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.conditionsEditor.startItemEdition(triggerCondition)
        editor.conditionsEditor.upsertEditedItem()

        assertEquals(listOf(screenCondition, triggerCondition), editor.editedItem.value?.conditions)
    }

    @Test
    fun `delete in conditions editor updates edited event conditions`() {
        val condition = triggerCondition(1)
        val event = event(1, conditions = listOf(condition))
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.conditionsEditor.startItemEdition(condition)
        editor.conditionsEditor.deleteEditedItem()

        assertEquals(event.copy(conditions = emptyList()), editor.editedItem.value)
    }

    @Test
    fun `conditions editor update is ignored when no event is edited`() {
        editor.startEdition(listOf(event(1)))
        editor.conditionsEditor.startEdition(emptyList())

        editor.conditionsEditor.updateList(listOf(condition(1)))

        assertNull(editor.editedItem.value)
    }

    @Test
    fun `condition removal deletes clicks referencing it`() {
        val condition1 = condition(1)
        val condition2 = condition(2)
        val clickOnCondition1 = click(1, position = Position.Condition(ConditionTarget.Specific(condition1.id)))
        val clickOnCondition2 = click(2, position = Position.Condition(ConditionTarget.Specific(condition2.id)))
        val clickOnCoordinates = click(3, position = coordinates())
        val pause = pause(4)
        val event = event(
            id = 1,
            conditions = listOf(condition1, condition2),
            actions = listOf(clickOnCondition1, clickOnCondition2, clickOnCoordinates, pause),
        )
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.conditionsEditor.startItemEdition(condition1)
        editor.conditionsEditor.deleteEditedItem()

        val expectedActions = listOf(clickOnCondition2, clickOnCoordinates, pause)
        assertEquals(expectedActions, editor.actionsEditor.editedList.value)
        assertEquals(event.copy(conditions = listOf(condition2), actions = expectedActions), editor.editedItem.value)
    }

    @Test
    fun `condition update keeps clicks on the first detected condition and on existing conditions`() {
        val condition1 = condition(1)
        val clickOnCondition = click(1, position = Position.Condition(ConditionTarget.Specific(condition1.id)))
        val clickOnFirstDetected = click(2, position = Position.Condition(ConditionTarget.FirstDetected))
        val clickOnCoordinates = click(3, position = coordinates())
        val event = event(
            id = 1,
            conditions = listOf(condition1),
            actions = listOf(clickOnCondition, clickOnFirstDetected, clickOnCoordinates),
        )
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        val condition2 = condition(2)
        editor.conditionsEditor.startItemEdition(condition2)
        editor.conditionsEditor.upsertEditedItem()

        assertEquals(event.actions, editor.actionsEditor.editedList.value)
        assertEquals(event.copy(conditions = listOf(condition1, condition2)), editor.editedItem.value)
    }

    @Test
    fun `condition removal deletes the clicks on it`() {
        val condition1 = condition(1)
        val condition2 = condition(2)
        val clickOnCondition1 = click(1, position = Position.Condition(ConditionTarget.Specific(condition1.id)))
        val clickOnCondition2 = click(2, position = Position.Condition(ConditionTarget.Specific(condition2.id)))
        val clickOnFirstDetected = click(3, position = Position.Condition(ConditionTarget.FirstDetected))
        val event = event(
            id = 1,
            conditions = listOf(condition1, condition2),
            actions = listOf(clickOnCondition1, clickOnCondition2, clickOnFirstDetected),
        )
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.conditionsEditor.startItemEdition(condition1)
        editor.conditionsEditor.deleteEditedItem()

        assertEquals(listOf(clickOnCondition2, clickOnFirstDetected), editor.actionsEditor.editedList.value)
    }

    @Test
    fun `condition removal deletes the clicks with an offset and the gestures on it`() {
        val condition1 = condition(1)
        val condition2 = condition(2)
        val clickWithOffsetOnCondition1 = Click(
            id = Identifier(databaseId = 1),
            eventId = EVENT_ID,
            name = "click",
            priority = 0,
            pressDuration = 100L,
            position = coordinates(),
            offset = Position.Condition(ConditionTarget.Specific(condition1.id)),
        )
        val gestureOnCondition1 = gesture(2, Position.Condition(ConditionTarget.Specific(condition1.id)))
        val gestureOnCondition2 = gesture(3, Position.Condition(ConditionTarget.Specific(condition2.id)))
        val event = event(
            id = 1,
            conditions = listOf(condition1, condition2),
            actions = listOf(clickWithOffsetOnCondition1, gestureOnCondition1, gestureOnCondition2),
        )
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.conditionsEditor.startItemEdition(condition1)
        editor.conditionsEditor.deleteEditedItem()

        assertEquals(listOf(gestureOnCondition2), editor.actionsEditor.editedList.value)
    }

    @Test
    fun `first condition removal merges its links into the edited event`() {
        // (C1 AND C2) OR C3, deleting C1 gives (C2) OR C3
        val condition1 = condition(1).copyCondition(link = ConditionLink(openingParentheses = 1))
        val condition2 = condition(2).copyCondition(link = ConditionLink(closingParentheses = 1))
        val condition3 = condition(3).copyCondition(link = ConditionLink(operator = OR))
        val event = event(id = 1, conditions = listOf(condition1, condition2, condition3))
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.conditionsEditor.startItemEdition(condition1)
        editor.conditionsEditor.deleteEditedItem()

        val conditions = editor.editedItem.value!!.conditions
        assertEquals(listOf(condition2.id, condition3.id), conditions.map { it.id })
        assertEquals(
            listOf(ConditionLink(openingParentheses = 1, closingParentheses = 1), ConditionLink(operator = OR)),
            conditions.map { it.link },
        )
        assertTrue(conditions.isConditionExpressionValid())
    }

    @Test
    fun `restoring the conditions and actions undoes added and deleted conditions`() {
        val condition1 = condition(1).copyCondition(link = ConditionLink(openingParentheses = 1))
        val condition2 = condition(2).copyCondition(link = ConditionLink(operator = OR, closingParentheses = 1))
        val clickOnCondition1 = click(1, position = Position.Condition(ConditionTarget.Specific(condition1.id)))
        val event = event(id = 1, conditions = listOf(condition1, condition2), actions = listOf(clickOnCondition1))
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)
        val initialConditions = editor.conditionsEditor.editedList.value!!
        val initialActions = editor.actionsEditor.editedList.value!!

        editor.conditionsEditor.startItemEdition(condition1)
        editor.conditionsEditor.deleteEditedItem()
        editor.conditionsEditor.startItemEdition(condition(3))
        editor.conditionsEditor.upsertEditedItem()
        assertEquals(emptyList<Action>(), editor.actionsEditor.editedList.value)

        editor.conditionsEditor.updateList(initialConditions)
        editor.actionsEditor.updateList(initialActions)

        assertEquals(event, editor.editedItem.value)
    }

    @Test
    fun `condition removal deletes change counters using it as operation value`() {
        val condition1 = condition(1)
        val condition2 = condition(2)
        val counterOnCondition1 = changeCounter(1, conditionValue(condition1.id))
        val counterOnCondition2 = changeCounter(2, conditionValue(condition2.id))
        val counterOnNumber = changeCounter(3, CounterOperationValue.Number(2.0))
        val event = event(
            id = 1,
            conditions = listOf(condition1, condition2),
            actions = listOf(counterOnCondition1, counterOnCondition2, counterOnNumber),
        )
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.conditionsEditor.startItemEdition(condition1)
        editor.conditionsEditor.deleteEditedItem()

        val expectedActions = listOf(counterOnCondition2, counterOnNumber)
        assertEquals(expectedActions, editor.actionsEditor.editedList.value)
        assertEquals(event.copy(conditions = listOf(condition2), actions = expectedActions), editor.editedItem.value)

        editor.stopItemEdition()
        editor.stopEdition()
    }

    @Test
    fun `condition removal keeps change counters on the first detected condition`() {
        val condition1 = condition(1)
        val condition2 = condition(2)
        val counterOnFirstDetected = changeCounter(1, CounterOperationValue.Condition(
            target = ConditionTarget.FirstDetected,
            positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
        ))
        val event = event(
            id = 1,
            conditions = listOf(condition1, condition2),
            actions = listOf(counterOnFirstDetected),
        )
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.conditionsEditor.startItemEdition(condition1)
        editor.conditionsEditor.deleteEditedItem()
        editor.conditionsEditor.startItemEdition(condition2)
        editor.conditionsEditor.deleteEditedItem()

        assertEquals(listOf(counterOnFirstDetected), editor.actionsEditor.editedList.value)
        assertFalse(editor.actionsEditor.itemCanBeSaved(counterOnFirstDetected, editor.editedItem.value))

        editor.stopItemEdition()
        editor.stopEdition()
    }

    @Test
    fun `condition removal keeps change counters without selected condition`() {
        val condition1 = condition(1)
        val condition2 = condition(2)
        val counterWithoutCondition = changeCounter(1, CounterOperationValue.Condition(
            target = null,
            positionType = CounterOperationValue.Condition.PositionType.CONDITION_LEFT,
        ))
        val event = event(
            id = 1,
            conditions = listOf(condition1, condition2),
            actions = listOf(counterWithoutCondition),
        )
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)

        editor.conditionsEditor.startItemEdition(condition1)
        editor.conditionsEditor.deleteEditedItem()

        assertEquals(listOf(counterWithoutCondition), editor.actionsEditor.editedList.value)
    }

    @Test
    fun `edited event changes are only committed to list on upsert`() = runTest {
        val event = event(1, conditions = listOf(condition(1)))
        editor.startEdition(listOf(event))
        editor.startItemEdition(event)
        val action = pause(1)
        editor.actionsEditor.startItemEdition(action)
        editor.actionsEditor.upsertEditedItem()

        assertTrue(editor.editedItemState.first().hasChanged)
        assertFalse(editor.listState.first().hasChanged)

        editor.upsertEditedItem()

        assertEquals(listOf(event.copy(actions = listOf(action))), editor.editedList.value)
        assertTrue(editor.listState.first().hasChanged)
    }

    // --- deleteAllEventToggleReferencing ---

    @Test
    fun `deleteAllEventToggleReferencing removes event and toggles targeting it`() {
        val event1 = event(1)
        val toggleEvent2 = toggleEvent(2, targets = listOf(event1.id, Identifier(databaseId = 3)))
        val event2 = event(2, actions = listOf(toggleEvent2))
        val event3 = event(3, actions = listOf(toggleEvent(3, targets = listOf(event2.id)), pause(4)))
        editor.startEdition(listOf(event1, event2, event3))

        editor.deleteAllEventToggleReferencing(event1)

        val expectedToggleEvent2 = toggleEvent2.copy(
            eventToggles = toggleEvent2.eventToggles.filter { it.toggleTargetId != event1.id },
        )
        assertEquals(
            listOf(event2.copy(actions = listOf(expectedToggleEvent2)), event3.copy(priority = 1)),
            editor.editedList.value,
        )
    }

    @Test
    fun `deleteAllEventToggleReferencing keeps other events untouched`() {
        val event1 = event(1)
        val event2 = event(2, actions = listOf(pause(2)))
        editor.startEdition(listOf(event1, event2))

        editor.deleteAllEventToggleReferencing(event1)

        assertEquals(listOf(event2), editor.editedList.value)
    }

    @Test
    fun `deleteAllEventToggleReferencing keeps the toggles targeting a group with the same id`() {
        val event1 = event(OTHER_GROUP_ID.databaseId)
        val event2 = event(2, actions = listOf(toggleEvent(2, listOf(OTHER_GROUP_ID), ToggleTarget.EVENT_GROUP)))
        editor.startEdition(listOf(event1, event2))

        editor.deleteAllEventToggleReferencing(event1)

        assertEquals(listOf(event2), editor.editedList.value)
    }

    @Test
    fun `deleteAllEventToggleReferencing does nothing when edition is not started`() {
        editor.deleteAllEventToggleReferencing(event(1))

        assertNull(editor.editedList.value)
    }

    private fun event(
        id: Long,
        conditions: List<Condition> = emptyList(),
        actions: List<Action> = emptyList(),
        priority: Int = 0,
        groupId: Identifier = GROUP_ID,
    ) = testEvent(
        id = Identifier(databaseId = id),
        groupId = groupId,
        conditions = conditions,
        actions = actions,
        priority = priority,
    )

    private fun condition(id: Long) = ScreenCondition.Color(
        id = Identifier(databaseId = id),
        eventId = EVENT_ID,
        name = "condition",
        threshold = 10,
        shouldBeDetected = true,
        priority = 0,
        color = 0xFF0000,
        detectionArea = Rect(0, 0, 10, 10),
    )

    private fun triggerCondition(id: Long) = TriggerCondition.OnTimerReached(
        id = Identifier(databaseId = id),
        eventId = EVENT_ID,
        name = "trigger condition",
        priority = 0,
        durationMs = 1000L,
        restartWhenReached = false,
    )

    private fun click(id: Long, position: Position) = Click(
        id = Identifier(databaseId = id),
        eventId = EVENT_ID,
        name = "click",
        priority = 0,
        pressDuration = 100L,
        position = position,
    )

    private fun gesture(id: Long, position: Position) = Gesture(
        id = Identifier(databaseId = id),
        eventId = EVENT_ID,
        name = "gesture",
        priority = 0,
        fingers = listOf(
            GestureFinger(
                id = Identifier(databaseId = id * 100),
                startTimeMs = 0L,
                motions = listOf(
                    GestureFingerMotion.Press(Identifier(databaseId = id * 100 + 1), position, coordinates()),
                    GestureFingerMotion.Release(Identifier(databaseId = id * 100 + 2)),
                ),
            ),
        ),
    )

    private fun changeCounter(id: Long, operationValue: CounterOperationValue) = ChangeCounter(
        id = Identifier(databaseId = id),
        eventId = EVENT_ID,
        name = "counter",
        priority = 0,
        counterName = "counter",
        operation = ChangeCounter.OperationType.SET,
        operationValue = operationValue,
    )

    private fun conditionValue(conditionId: Identifier) = CounterOperationValue.Condition(
        target = ConditionTarget.Specific(conditionId),
        positionType = CounterOperationValue.Condition.PositionType.CONDITION_LEFT,
    )

    private fun coordinates() = Position.Coordinates(
        x = CoordinatesValue.Literal(10),
        y = CoordinatesValue.Literal(20),
    )

    private fun pause(id: Long) = Pause(
        id = Identifier(databaseId = id),
        eventId = EVENT_ID,
        name = "pause",
        priority = 0,
        pauseDuration = 100L,
    )

    private fun toggleEvent(
        id: Long,
        targets: List<Identifier>,
        targetType: ToggleTarget = ToggleTarget.EVENT,
    ) = ToggleEvent(
        id = Identifier(databaseId = id),
        eventId = EVENT_ID,
        name = "toggle",
        priority = 0,
        eventToggles = targets.mapIndexed { index, target ->
            EventToggle(
                id = Identifier(databaseId = id * 100 + index),
                actionId = Identifier(databaseId = id),
                toggleTarget = targetType,
                toggleTargetId = target,
                toggleType = ToggleEvent.ToggleType.ENABLE,
            )
        },
    )

    private fun scenario() = Scenario(
        id = SCENARIO_ID,
        name = "scenario",
        detectionQuality = 600,
    )

    private companion object {
        val SCENARIO_ID = Identifier(databaseId = 100L)
        val EVENT_ID = Identifier(databaseId = 10L)
        val GROUP_ID = Identifier(databaseId = 20L)
        val OTHER_GROUP_ID = Identifier(databaseId = 21L)
    }
}
