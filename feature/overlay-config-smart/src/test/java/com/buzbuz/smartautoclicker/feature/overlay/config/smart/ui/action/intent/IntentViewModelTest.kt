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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent

import android.content.ComponentName
import android.content.Context
import android.content.Intent as AndroidIntent
import android.content.SharedPreferences
import android.graphics.drawable.Drawable
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.application.AndroidApplicationInfo
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyMessage
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetActivityApplicationInfoUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetThirdPartyAppsStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetUsedThirdPartyMessagesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.ThirdPartyMessageGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.getIntentTargetItems
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.toSendingUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestThirdPartyRepository

import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class IntentViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk()
    private val mockGetActivityApplicationInfo: GetActivityApplicationInfoUseCase = mockk()
    private val mockPreferencesEditor: SharedPreferences.Editor = mockk(relaxed = true)
    private val mockPreferences: SharedPreferences = mockk(relaxed = true)
    private val mockContext: Context = mockk(relaxed = true)

    private val thirdPartyRepository = TestThirdPartyRepository()
    private val sentMessagesFlow = MutableStateFlow<Map<ThirdPartyApp, List<String>>>(emptyMap())
    private val mockGetUsedThirdPartyMessages: GetUsedThirdPartyMessagesUseCase = mockk {
        every { getSentMessages() } returns sentMessagesFlow
    }

    private lateinit var viewModel: IntentViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockContext.getSharedPreferences(any(), any()) } returns mockPreferences
        every { mockPreferences.edit() } returns mockPreferencesEditor
        every { mockPreferencesEditor.putString(any(), any()) } returns mockPreferencesEditor

        coEvery { mockGetActivityApplicationInfo(any()) } returns null

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditionRepository.isEditingAction } returns flowOf(true)
        every { mockEditionState.editedActionState } returns editedActionStateFlow
        every { mockEditionState.getEditedAction<Action>() } answers { editedActionStateFlow.value.value }
        every { mockEditionRepository.updateEditedAction(any()) } answers {
            editedActionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }
        every { mockEditionRepository.updateEditedIntentAndExtras(any()) } answers {
            editedActionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no action is edited`() = runTest {
        createViewModel(editedAction = null)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null when the edited action is not an intent`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `custom intent is displayed`() = runTest {
        val extra = intentExtra(key = "EXTRA_COUNT", value = 3)
        createViewModel(
            intent(
                target = IntentTarget.RAW,
                isBroadcast = true,
                intentAction = "com.example.ACTION",
                flags = 4,
                extras = listOf(extra),
            ),
            canBeSaved = true,
        )
        collectUiState()

        assertEquals(
            IntentUiState(
                canBeSaved = true,
                name = ACTION_NAME,
                nameError = false,
                target = IntentTarget.RAW,
                targets = getIntentTargetItems(emptyMap(), emptySet()),
                content = IntentContentUiState.Raw(
                    sendingType = IntentSendingTypeDropdownItem(isBroadcast = true),
                    intentAction = "com.example.ACTION",
                    intentActionError = false,
                    flags = "4",
                    componentName = "",
                    componentNameError = false,
                    extras = listOf(
                        IntentExtraItem(extra = extra, key = "EXTRA_COUNT", value = "3", nameInApp = null)
                    ),
                ),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `missing fields are displayed empty and in error`() = runTest {
        createViewModel(intent(target = IntentTarget.RAW).copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
        assertEquals("", content<IntentContentUiState.Raw>().intentAction)
        assertTrue(content<IntentContentUiState.Raw>().intentActionError)
        assertEquals("", content<IntentContentUiState.Raw>().flags)
    }

    @Test
    fun `component name is mandatory only to start an activity`() = runTest {
        createViewModel(intent(target = IntentTarget.RAW, isBroadcast = false))
        collectUiState()
        assertTrue(content<IntentContentUiState.Raw>().componentNameError)

        viewModel.setSendingType(IntentSendingTypeDropdownItem(isBroadcast = true))
        assertFalse(content<IntentContentUiState.Raw>().componentNameError)

        viewModel.setSendingType(IntentSendingTypeDropdownItem(isBroadcast = false))
        viewModel.setComponentName(COMPONENT_NAME.flattenToString())
        assertFalse(content<IntentContentUiState.Raw>().componentNameError)
        assertEquals(COMPONENT_NAME.flattenToString(), content<IntentContentUiState.Raw>().componentName)
    }

    @Test
    fun `application to start is displayed`() = runTest {
        val appInfo = AndroidApplicationInfo(COMPONENT_NAME, "Example", mockk<Drawable>())
        coEvery { mockGetActivityApplicationInfo(COMPONENT_NAME) } returns appInfo
        createViewModel(intent(target = IntentTarget.START_APP, componentName = COMPONENT_NAME))
        collectUiState()

        assertEquals(IntentContentUiState.StartApp(appInfo, applicationError = false), uiState().content)
    }

    @Test
    fun `missing application to start is in error`() = runTest {
        createViewModel(intent(target = IntentTarget.START_APP))
        collectUiState()

        assertEquals(IntentContentUiState.StartApp(null, applicationError = true), uiState().content)
    }

    @Test
    fun `application is only resolved to start it`() = runTest {
        createViewModel(intent(target = IntentTarget.RAW, componentName = COMPONENT_NAME))
        collectUiState()

        coVerify(exactly = 0) { mockGetActivityApplicationInfo(any()) }
    }

    @Test
    fun `message of a third party app is displayed`() = runTest {
        val extra = intentExtra(key = "Count", value = 3)
        thirdPartyRepository.getConnector(APP).testExtraNames = { keys -> keys.associateWith { "%${it.lowercase()}" } }
        createViewModel(intent(target = APP_TARGET, appMessage = "Morning", extras = listOf(extra)))
        collectUiState()

        assertEquals(
            IntentContentUiState.App(
                app = thirdPartyRepository.getConnector(APP).toSendingUiState("Morning", state = null),
                extras = listOf(IntentExtraItem(extra = extra, key = "Count", value = "3", nameInApp = "%count")),
            ),
            uiState().content,
        )
    }

    @Test
    fun `extras of a third party app can be kept as they are`() = runTest {
        createViewModel(intent(target = APP_TARGET, extras = listOf(intentExtra(key = "Count", value = 3))))
        collectUiState()

        assertNull(content<IntentContentUiState.App>().extras.single().nameInApp)
    }

    @Test
    fun `message of a third party app is updated`() = runTest {
        createViewModel(intent(target = APP_TARGET))
        collectUiState()
        assertTrue(content<IntentContentUiState.App>().app.messageError)

        viewModel.setAppMessage("Morning")

        assertEquals("Morning", editedAction().appMessage)
        assertFalse(content<IntentContentUiState.App>().app.messageError)
    }

    @Test
    fun `refresh updates the state of the third party apps`() = runTest {
        thirdPartyRepository.getConnector(APP).testMessages = listOf(ThirdPartyMessage("Morning", "Home"))
        createViewModel(intent(target = IntentTarget.RAW))
        collectUiState()
        assertFalse(APP_TARGET in uiState().targets.map { it.value })

        viewModel.refreshThirdPartyApps()
        assertEquals(IntentTarget.entries, uiState().targets.map { it.value })

        viewModel.setTarget(APP_TARGET)
        assertEquals(
            listOf(ThirdPartyMessageGroup("Home", listOf("Morning"))),
            content<IntentContentUiState.App>().app.messageGroups,
        )
        assertNull(content<IntentContentUiState.App>().app.problem)
    }

    @Test
    fun `missing third party app is only listed when it is the initial target`() = runTest {
        thirdPartyRepository.connectors.values.forEach { it.testStatus = NOT_INSTALLED }
        createViewModel(intent(target = APP_TARGET, appMessage = "Morning"))
        collectUiState()
        viewModel.refreshThirdPartyApps()
        val expectedTargets = IntentTarget.entries.filter { it.app == null || it == APP_TARGET }

        assertEquals(expectedTargets, uiState().targets.map { it.value })
        assertEquals(NOT_INSTALLED, content<IntentContentUiState.App>().app.problem)

        viewModel.setTarget(IntentTarget.RAW)

        assertEquals(expectedTargets, uiState().targets.map { it.value })
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(intent())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `values of each target are kept when switching`() = runTest {
        val rawIntent = intent(
            target = IntentTarget.RAW,
            isBroadcast = true,
            intentAction = "com.example.ACTION",
            extras = listOf(intentExtra(key = "EXTRA_COUNT", value = 3)),
        )
        createViewModel(rawIntent)

        viewModel.setTarget(APP_TARGET)
        assertEquals(intent(target = APP_TARGET), editedAction())
        viewModel.setAppMessage("Morning")

        viewModel.setTarget(IntentTarget.RAW)
        assertEquals(rawIntent, editedAction())

        viewModel.setTarget(APP_TARGET)
        assertEquals(intent(target = APP_TARGET, appMessage = "Morning"), editedAction())
    }

    @Test
    fun `same target does not modify the action`() = runTest {
        createViewModel(intent(target = IntentTarget.RAW, isBroadcast = true))

        viewModel.setTarget(IntentTarget.RAW)

        verify(exactly = 0) { mockEditionRepository.updateEditedIntentAndExtras(any()) }
    }

    @Test
    fun `selected activity is started with the default parameters`() = runTest {
        createViewModel(intent(isBroadcast = true))

        viewModel.setActivitySelected(COMPONENT_NAME)

        assertFalse(editedAction().isBroadcast)
        assertEquals(AndroidIntent.ACTION_MAIN, editedAction().intentAction)
        assertEquals(
            AndroidIntent.FLAG_ACTIVITY_NEW_TASK or AndroidIntent.FLAG_ACTIVITY_CLEAR_TOP,
            editedAction().flags,
        )
        assertEquals(COMPONENT_NAME, editedAction().componentName)
    }

    @Test
    fun `intent action is updated`() = runTest {
        createViewModel(intent())

        viewModel.setIntentAction("com.example.ACTION")

        assertEquals("com.example.ACTION", editedAction().intentAction)
        assertEquals("com.example.ACTION", viewModel.getIntentAction())
    }

    @Test
    fun `typed flags are updated`() = runTest {
        createViewModel(intent())

        viewModel.setIntentFlags("12")
        assertEquals(12, editedAction().flags)
        assertEquals(12, viewModel.getIntentFlags())

        viewModel.setIntentFlags("")
        assertNull(editedAction().flags)
        assertEquals(0, viewModel.getIntentFlags())
    }

    @Test
    fun `selected flags are updated`() = runTest {
        createViewModel(intent())

        viewModel.setIntentFlags(AndroidIntent.FLAG_ACTIVITY_NEW_TASK)

        assertEquals(AndroidIntent.FLAG_ACTIVITY_NEW_TASK, editedAction().flags)
    }

    @Test
    fun `invalid component name removes it`() = runTest {
        createViewModel(intent(componentName = COMPONENT_NAME))

        viewModel.setComponentName("invalid")

        assertNull(editedAction().componentName)
    }

    @Test
    fun `selected component name is updated`() = runTest {
        createViewModel(intent())

        viewModel.setComponentName(COMPONENT_NAME)

        assertEquals(COMPONENT_NAME, editedAction().componentName)
    }

    @Test
    fun `broadcast state of the edited intent is provided`() = runTest {
        createViewModel(intent(isBroadcast = true))
        assertTrue(viewModel.isIntentBroadcast())

        viewModel.setSendingType(IntentSendingTypeDropdownItem(isBroadcast = false))
        assertFalse(viewModel.isIntentBroadcast())
    }

    @Test
    fun `intent fields are not set on another action type`() = runTest {
        createViewModel(systemAction())

        viewModel.setTarget(IntentTarget.RAW)
        viewModel.setAppMessage("message")
        viewModel.setActivitySelected(COMPONENT_NAME)
        viewModel.setSendingType(IntentSendingTypeDropdownItem(isBroadcast = true))
        viewModel.setIntentAction("action")
        viewModel.setIntentFlags(1)
        viewModel.setComponentName(COMPONENT_NAME)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
        verify(exactly = 0) { mockEditionRepository.updateEditedIntentAndExtras(any()) }
        assertNull(viewModel.getIntentAction())
        assertEquals(0, viewModel.getIntentFlags())
        assertFalse(viewModel.isIntentBroadcast())
    }

    @Test
    fun `extra edition is started`() = runTest {
        val extra = intentExtra(key = null, value = null)
        every { mockEditedItemsBuilder.createNewIntentExtra() } returns extra
        createViewModel(intent())

        val newExtra = viewModel.createNewExtra()
        viewModel.startExtraEdition(newExtra)

        assertSame(extra, newExtra)
        verify { mockEditionRepository.startIntentExtraEdition(extra) }
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(intent())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setIntentAction("action")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save keeps the target as default and ends the action edition`() = runTest {
        IntentTarget.entries.forEach { target ->
            createViewModel(intent(target = target))

            viewModel.saveAction()

            verify { mockPreferencesEditor.putString(any(), target.name) }
        }
        verify(exactly = IntentTarget.entries.size) { mockEditionRepository.upsertEditedAction() }
    }

    @Test
    fun `save only keeps the values of the selected target`() = runTest {
        val extras = listOf(intentExtra(key = "EXTRA_COUNT", value = 3))
        createViewModel(
            intent(
                target = APP_TARGET,
                isBroadcast = true,
                intentAction = "com.example.ACTION",
                flags = 4,
                extras = extras,
                appMessage = "Morning",
            )
        )

        viewModel.saveAction()

        assertEquals(intent(target = APP_TARGET, extras = extras, appMessage = "Morning"), editedAction())
        verifyOrder {
            mockEditionRepository.updateEditedAction(any())
            mockEditionRepository.upsertEditedAction()
        }
    }

    @Test
    fun `delete and discard end the action edition without keeping the target`() = runTest {
        createViewModel(intent())

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }

        verify(exactly = 0) { mockPreferences.edit() }
    }

    @Test
    fun `messages already sent to the app can be picked`() = runTest {
        createViewModel(intent(target = APP_TARGET, appMessage = "Morning"))
        collectUiState()
        assertTrue(content<IntentContentUiState.App>().app.messageGroups.isEmpty())

        sentMessagesFlow.value = mapOf(APP to listOf("Evening", "Morning"))

        assertEquals(
            listOf(ThirdPartyMessageGroup(null, listOf("Evening", "Morning"))),
            content<IntentContentUiState.App>().app.messageGroups,
        )
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = IntentViewModel(
            context = mockContext,
            editionRepository = mockEditionRepository,
            editAction = EditActionUseCase(mockEditionRepository),
            thirdPartyRepository = thirdPartyRepository,
            getThirdPartyAppsState = GetThirdPartyAppsStateUseCase(
                context = mockContext,
                ioDispatcher = UnconfinedTestDispatcher(),
                thirdPartyRepository = thirdPartyRepository,
            ),
            getActivityApplicationInfo = mockGetActivityApplicationInfo,
            getUsedThirdPartyMessages = mockGetUsedThirdPartyMessages,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): IntentUiState =
        checkNotNull(viewModel.uiState.value)

    private inline fun <reified T : IntentContentUiState> content(): T =
        uiState().content as T

    private fun editedAction(): Intent =
        editedActionStateFlow.value.value as Intent

    private fun intent(
        target: IntentTarget = IntentTarget.START_APP,
        isBroadcast: Boolean = false,
        intentAction: String? = null,
        componentName: ComponentName? = null,
        flags: Int? = null,
        extras: List<IntentExtra<out Any>>? = null,
        appMessage: String? = null,
    ) = Intent(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        target = target,
        isBroadcast = isBroadcast,
        intentAction = intentAction,
        componentName = componentName,
        flags = flags,
        extras = extras,
        appMessage = appMessage,
    )

    private fun intentExtra(key: String?, value: Any?) = IntentExtra<Any>(
        id = Identifier(id = 10L),
        actionId = ACTION_ID,
        key = key,
        value = value,
    )

    private fun systemAction() = SystemAction(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        type = SystemAction.Type.BACK,
    )
}

private val ACTION_ID = Identifier(id = 1L)
private val EVENT_ID = Identifier(id = 2L)
private const val ACTION_NAME = "Action"
private val COMPONENT_NAME = ComponentName("com.example.app", "com.example.app.MainActivity")
private val APP_TARGET = IntentTarget.entries.first { it.app != null }
private val APP = checkNotNull(APP_TARGET.app)
private val NOT_INSTALLED = ThirdPartyAppStatus.NotInstalled("com.example.app")
