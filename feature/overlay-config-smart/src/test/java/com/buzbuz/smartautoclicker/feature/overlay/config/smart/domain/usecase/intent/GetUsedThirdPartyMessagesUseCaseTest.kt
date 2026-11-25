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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GetUsedThirdPartyMessagesUseCaseTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val allActionsFlow = MutableStateFlow<List<Action>>(emptyList())
    private val allConditionsFlow = MutableStateFlow<List<Condition>>(emptyList())
    private val allEditedEventsFlow = MutableStateFlow<List<Event>>(emptyList())
    private val editedEventStateFlow =
        MutableStateFlow(EditedElementState<Event>(value = null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk()
    private val mockEditionRepository: EditionRepository = mockk()
    private val mockSmartRepository: SmartRepository = mockk()

    private lateinit var useCase: GetUsedThirdPartyMessagesUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.allEditedEventsFlow } returns allEditedEventsFlow
        every { mockEditionState.editedEventState } returns editedEventStateFlow
        every { mockSmartRepository.allActions } returns allActionsFlow
        every { mockSmartRepository.allConditions } returns allConditionsFlow

        useCase = GetUsedThirdPartyMessagesUseCase(testDispatcher, mockEditionRepository, mockSmartRepository)
    }

    @Test
    fun `there are no messages without actions and conditions`() = runTest(testDispatcher) {
        assertTrue(sentMessages().isEmpty())
        assertTrue(receivedMessages().isEmpty())
    }

    @Test
    fun `messages are sorted by app without duplicates`() = runTest(testDispatcher) {
        allActionsFlow.value = listOf(
            intent(SAVED_EVENT_ID, "open"),
            intent(SAVED_EVENT_ID, "close"),
            intent(SAVED_EVENT_ID, "open"),
            intent(SAVED_EVENT_ID, "task", IntentTarget.TASKER),
        )
        allConditionsFlow.value = listOf(
            condition(SAVED_EVENT_ID, "opened"),
            condition(SAVED_EVENT_ID, "closed"),
            condition(SAVED_EVENT_ID, "opened"),
        )

        assertEquals(
            mapOf(
                ThirdPartyApp.MACRODROID to listOf("close", "open"),
                ThirdPartyApp.TASKER to listOf("task"),
            ),
            sentMessages(),
        )
        assertEquals(mapOf(ThirdPartyApp.MACRODROID to listOf("closed", "opened")), receivedMessages())
    }

    @Test
    fun `items without app or without message are ignored`() = runTest(testDispatcher) {
        allActionsFlow.value = listOf(
            intent(SAVED_EVENT_ID, "raw", IntentTarget.RAW),
            intent(SAVED_EVENT_ID, null),
            mockk<Click>(relaxed = true),
        )
        allConditionsFlow.value = listOf(
            condition(SAVED_EVENT_ID, "raw", BroadcastSource.RAW),
            condition(SAVED_EVENT_ID, null),
            mockk<TriggerCondition.OnTimerReached>(relaxed = true),
        )

        assertTrue(sentMessages().isEmpty())
        assertTrue(receivedMessages().isEmpty())
    }

    @Test
    fun `edited scenario replaces its saved events`() = runTest(testDispatcher) {
        allActionsFlow.value = listOf(intent(SCENARIO_EVENT_ID, "before"), intent(SAVED_EVENT_ID, "other"))
        allConditionsFlow.value = listOf(condition(SCENARIO_EVENT_ID, "before"), condition(SAVED_EVENT_ID, "other"))
        allEditedEventsFlow.value = listOf(event(SCENARIO_EVENT_ID, "after"))

        assertEquals(mapOf(ThirdPartyApp.MACRODROID to listOf("after", "other")), sentMessages())
        assertEquals(mapOf(ThirdPartyApp.MACRODROID to listOf("after", "other")), receivedMessages())
    }

    @Test
    fun `edited event replaces the one of the scenario`() = runTest(testDispatcher) {
        allEditedEventsFlow.value = listOf(event(SCENARIO_EVENT_ID, "before"))
        editedEventStateFlow.value =
            EditedElementState(event(SCENARIO_EVENT_ID, "after"), hasChanged = true, canBeSaved = true)

        assertEquals(mapOf(ThirdPartyApp.MACRODROID to listOf("after")), sentMessages())
        assertEquals(mapOf(ThirdPartyApp.MACRODROID to listOf("after")), receivedMessages())
    }

    @Test
    fun `new edited event is added to the ones of the scenario`() = runTest(testDispatcher) {
        allEditedEventsFlow.value = listOf(event(SCENARIO_EVENT_ID, "scenario"))
        editedEventStateFlow.value =
            EditedElementState(event(NEW_EVENT_ID, "new"), hasChanged = true, canBeSaved = true)

        assertEquals(mapOf(ThirdPartyApp.MACRODROID to listOf("new", "scenario")), sentMessages())
        assertEquals(mapOf(ThirdPartyApp.MACRODROID to listOf("new", "scenario")), receivedMessages())
    }

    private suspend fun sentMessages(): Map<ThirdPartyApp, List<String>> =
        useCase.getSentMessages().first()

    private suspend fun receivedMessages(): Map<ThirdPartyApp, List<String>> =
        useCase.getReceivedMessages().first()

    private fun event(eventId: Identifier, message: String): Event =
        mockk(relaxed = true) {
            every { id } returns eventId
            every { actions } returns listOf(intent(eventId, message))
            every { conditions } returns listOf(condition(eventId, message))
        }

    private fun intent(
        eventId: Identifier,
        message: String?,
        target: IntentTarget = IntentTarget.MACRODROID,
    ): Intent =
        mockk {
            every { this@mockk.eventId } returns eventId
            every { this@mockk.target } returns target
            every { appMessage } returns message
        }

    private fun condition(
        eventId: Identifier,
        message: String?,
        source: BroadcastSource = BroadcastSource.MACRODROID,
    ): TriggerCondition.OnBroadcastReceived =
        mockk {
            every { this@mockk.eventId } returns eventId
            every { this@mockk.source } returns source
            every { appMessage } returns message
        }

    private companion object {
        val SCENARIO_EVENT_ID = Identifier(databaseId = 10L)
        val SAVED_EVENT_ID = Identifier(databaseId = 11L)
        val NEW_EVENT_ID = Identifier(databaseId = 12L)
    }
}
