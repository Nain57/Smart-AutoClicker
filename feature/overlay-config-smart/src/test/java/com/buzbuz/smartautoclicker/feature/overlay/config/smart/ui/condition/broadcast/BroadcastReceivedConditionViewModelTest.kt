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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditTriggerConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetThirdPartyAppsStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetUsedThirdPartyMessagesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.ThirdPartyMessageGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.getBroadcastSourceItems
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.toReceptionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestThirdPartyRepository

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BroadcastReceivedConditionViewModelTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<TriggerCondition>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private val thirdPartyRepository = TestThirdPartyRepository()
    private val receivedMessagesFlow = MutableStateFlow<Map<ThirdPartyApp, List<String>>>(emptyMap())
    private val mockGetUsedThirdPartyMessages: GetUsedThirdPartyMessagesUseCase = mockk {
        every { getReceivedMessages() } returns receivedMessagesFlow
    }

    private lateinit var viewModel: BroadcastReceivedConditionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingCondition } returns flowOf(true)
        every { mockEditionState.editedTriggerConditionState } returns editedConditionStateFlow
        every { mockEditionState.getEditedCondition<TriggerCondition>() } answers { editedConditionStateFlow.value.value }
        every { mockEditionRepository.updateEditedCondition(any()) } answers {
            editedConditionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no condition is edited`() = runTest {
        createViewModel(editedCondition = null)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null when the edited condition is not a broadcast`() = runTest {
        createViewModel(timerCondition())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `system event condition is displayed`() = runTest {
        createViewModel(broadcastCondition(), canBeSaved = true)
        collectUiState()

        assertEquals(
            BroadcastReceivedConditionUiState(
                canBeSaved = true,
                name = CONDITION_NAME,
                nameError = false,
                source = BroadcastSource.SYSTEM,
                sources = getBroadcastSourceItems(emptyMap(), emptySet()),
                content = BroadcastContentUiState.System(SystemBroadcast.SCREEN_ON),
                clearWhenVerified = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `missing system event is displayed`() = runTest {
        createViewModel(broadcastCondition().copy(intentAction = ""))
        collectUiState()

        assertEquals(BroadcastContentUiState.System(event = null), uiState().content)
    }

    @Test
    fun `custom broadcast condition is displayed`() = runTest {
        createViewModel(broadcastCondition().copy(source = BroadcastSource.RAW))
        collectUiState()

        assertEquals(BroadcastContentUiState.Raw(INTENT_ACTION, intentActionError = false), uiState().content)
    }

    @Test
    fun `third party app condition is displayed`() = runTest {
        createViewModel(appCondition("door_open"))
        collectUiState()

        assertEquals(
            BroadcastContentUiState.App(
                thirdPartyRepository.getConnector(APP).toReceptionUiState("door_open", state = null)
            ),
            uiState().content,
        )
    }

    @Test
    fun `message of a third party app is updated`() = runTest {
        createViewModel(appCondition(message = null))
        collectUiState()
        assertTrue((uiState().content as BroadcastContentUiState.App).app.messageError)

        viewModel.setAppMessage("door_open")

        assertEquals("door_open", editedCondition().appMessage)
        assertFalse((uiState().content as BroadcastContentUiState.App).app.messageError)
    }

    @Test
    fun `refresh updates the state of the third party apps, without their messages`() = runTest {
        createViewModel(broadcastCondition())
        collectUiState()
        assertFalse(APP_SOURCE in uiState().sources.map { it.value })

        viewModel.refreshThirdPartyApps()

        assertEquals(BroadcastSource.entries, uiState().sources.map { it.value })
        assertEquals(0, thirdPartyRepository.getConnector(APP).messagesRequestCount)
    }

    @Test
    fun `missing third party app is only listed when it is the initial source`() = runTest {
        thirdPartyRepository.connectors.values.forEach { it.testStatus = NOT_INSTALLED }
        createViewModel(appCondition("door_open"))
        collectUiState()
        viewModel.refreshThirdPartyApps()
        val expectedSources = BroadcastSource.entries.filter { it.app == null || it == APP_SOURCE }

        assertEquals(expectedSources, uiState().sources.map { it.value })
        assertEquals(NOT_INSTALLED, (uiState().content as BroadcastContentUiState.App).app.problem)

        viewModel.setSource(BroadcastSource.RAW)

        assertEquals(expectedSources, uiState().sources.map { it.value })
    }

    @Test
    fun `values of each source are kept when switching`() = runTest {
        createViewModel(broadcastCondition())

        viewModel.setSource(APP_SOURCE)
        assertEquals(appCondition(message = null), editedCondition())
        viewModel.setAppMessage("door_open")

        viewModel.setSource(BroadcastSource.SYSTEM)
        assertEquals(broadcastCondition(), editedCondition())

        viewModel.setSource(APP_SOURCE)
        assertEquals(appCondition("door_open"), editedCondition())
    }

    @Test
    fun `clear when verified is updated`() = runTest {
        createViewModel(broadcastCondition())
        collectUiState()

        viewModel.setClearWhenVerified(false)

        assertFalse(editedCondition().clearWhenVerified)
        assertFalse(uiState().clearWhenVerified)
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(broadcastCondition())
        collectUiState()

        viewModel.setName("")

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(broadcastCondition())

        viewModel.setName("New name")

        assertEquals("New name", editedCondition().name)
    }

    @Test
    fun `empty intent action is in error`() = runTest {
        createViewModel(broadcastCondition().copy(source = BroadcastSource.RAW))
        collectUiState()

        viewModel.setIntentAction("")

        assertEquals(BroadcastContentUiState.Raw("", intentActionError = true), uiState().content)
    }

    @Test
    fun `intent action is updated`() = runTest {
        createViewModel(broadcastCondition())

        viewModel.setIntentAction("android.intent.action.BATTERY_LOW")

        assertEquals("android.intent.action.BATTERY_LOW", editedCondition().intentAction)
    }

    @Test
    fun `intent action does not change the source`() = runTest {
        createViewModel(broadcastCondition().copy(source = BroadcastSource.RAW))

        viewModel.setIntentAction(SystemBroadcast.BATTERY_LOW.action)

        assertEquals(BroadcastSource.RAW, editedCondition().source)
    }

    @Test
    fun `intent action of the edited condition is provided`() = runTest {
        createViewModel(broadcastCondition())

        assertEquals(INTENT_ACTION, viewModel.getIntentAction())
    }

    @Test
    fun `no intent action is provided when the edited condition is not a broadcast`() = runTest {
        createViewModel(timerCondition())

        assertNull(viewModel.getIntentAction())
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(broadcastCondition())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setIntentAction("android.intent.action.BATTERY_LOW")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the condition edition`() = runTest {
        createViewModel(broadcastCondition())

        viewModel.saveCondition()
        verify { mockEditionRepository.upsertEditedCondition() }

        viewModel.deleteCondition()
        verify { mockEditionRepository.deleteEditedCondition() }

        viewModel.discardCondition()
        verify { mockEditionRepository.stopConditionEdition() }
    }

    @Test
    fun `save only keeps the values of the selected source`() = runTest {
        createViewModel(appCondition("door_open").copy(intentAction = INTENT_ACTION))

        viewModel.saveCondition()

        assertEquals(appCondition("door_open"), editedCondition())
        verifyOrder {
            mockEditionRepository.updateEditedCondition(any())
            mockEditionRepository.upsertEditedCondition()
        }
    }

    @Test
    fun `messages already received from the app can be picked`() = runTest {
        createViewModel(appCondition("door_open"))
        collectUiState()
        assertTrue((uiState().content as BroadcastContentUiState.App).app.messageGroups.isEmpty())

        receivedMessagesFlow.value = mapOf(APP to listOf("door_close", "door_open"))

        assertEquals(
            listOf(ThirdPartyMessageGroup(null, listOf("door_close", "door_open"))),
            (uiState().content as BroadcastContentUiState.App).app.messageGroups,
        )
    }

    private fun createViewModel(editedCondition: TriggerCondition?, canBeSaved: Boolean = false) {
        editedConditionStateFlow.value =
            EditedElementState(editedCondition, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = BroadcastReceivedConditionViewModel(
            editTriggerCondition = EditTriggerConditionUseCase(mockEditionRepository),
            thirdPartyRepository = thirdPartyRepository,
            getThirdPartyAppsState = GetThirdPartyAppsStateUseCase(
                context = mockk(relaxed = true),
                ioDispatcher = UnconfinedTestDispatcher(),
                thirdPartyRepository = thirdPartyRepository,
            ),
            getUsedThirdPartyMessages = mockGetUsedThirdPartyMessages,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): BroadcastReceivedConditionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedCondition(): TriggerCondition.OnBroadcastReceived =
        editedConditionStateFlow.value.value as TriggerCondition.OnBroadcastReceived

    private fun broadcastCondition() = TriggerCondition.OnBroadcastReceived(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        source = BroadcastSource.SYSTEM,
        intentAction = INTENT_ACTION,
    )

    private fun appCondition(message: String?) =
        broadcastCondition().copy(source = APP_SOURCE, intentAction = "", appMessage = message)

    private fun timerCondition() = TriggerCondition.OnTimerReached(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        durationMs = 1_000,
        restartWhenReached = false,
    )
}

private val EVENT_ID = Identifier(id = 2L)
private const val CONDITION_NAME = "Condition"
private const val INTENT_ACTION = "android.intent.action.SCREEN_ON"
private val APP_SOURCE = BroadcastSource.entries.first { it.app != null }
private val APP = checkNotNull(APP_SOURCE.app)
private val NOT_INSTALLED = ThirdPartyAppStatus.NotInstalled("com.example.app")
