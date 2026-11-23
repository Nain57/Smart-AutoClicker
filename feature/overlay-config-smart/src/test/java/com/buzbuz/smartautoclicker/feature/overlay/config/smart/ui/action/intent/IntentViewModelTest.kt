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

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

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

    private lateinit var viewModel: IntentViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockContext.getSharedPreferences(any(), any()) } returns mockPreferences
        every { mockPreferences.edit() } returns mockPreferencesEditor
        every { mockPreferencesEditor.putBoolean(any(), any()) } returns mockPreferencesEditor

        coEvery { mockGetActivityApplicationInfo(any()) } returns null

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditionRepository.isEditingAction } returns flowOf(true)
        every { mockEditionState.editedActionState } returns editedActionStateFlow
        every { mockEditionState.getEditedAction<Action>() } answers { editedActionStateFlow.value.value }
        every { mockEditionRepository.updateEditedAction(any()) } answers {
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
    fun `advanced intent is displayed`() = runTest {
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
                isAdvanced = true,
                application = null,
                sendingType = IntentSendingTypeDropdownItem(isBroadcast = true),
                intentAction = "com.example.ACTION",
                intentActionError = false,
                flags = "4",
                componentName = "",
                componentNameError = false,
                extras = listOf(IntentExtraItem(extra = extra, key = "EXTRA_COUNT", value = "3")),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `missing fields are displayed empty and in error`() = runTest {
        createViewModel(intent().copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
        assertEquals("", uiState().intentAction)
        assertTrue(uiState().intentActionError)
        assertEquals("", uiState().flags)
        assertFalse(uiState().isAdvanced)
    }

    @Test
    fun `component name is mandatory only to start an activity`() = runTest {
        createViewModel(intent(target = IntentTarget.RAW, isBroadcast = false))
        collectUiState()
        assertTrue(uiState().componentNameError)

        viewModel.setSendingType(IntentSendingTypeDropdownItem(isBroadcast = true))
        assertFalse(uiState().componentNameError)

        viewModel.setSendingType(IntentSendingTypeDropdownItem(isBroadcast = false))
        viewModel.setComponentName(COMPONENT_NAME.flattenToString())
        assertFalse(uiState().componentNameError)
        assertEquals(COMPONENT_NAME.flattenToString(), uiState().componentName)
    }

    @Test
    fun `application of the activity is displayed in simple mode`() = runTest {
        val appInfo = AndroidApplicationInfo(COMPONENT_NAME, "Example", mockk<Drawable>())
        coEvery { mockGetActivityApplicationInfo(COMPONENT_NAME) } returns appInfo
        createViewModel(intent(target = IntentTarget.START_APP, componentName = COMPONENT_NAME))
        collectUiState()

        assertSame(appInfo, uiState().application)
    }

    @Test
    fun `application is not resolved in advanced mode`() = runTest {
        createViewModel(intent(target = IntentTarget.RAW, componentName = COMPONENT_NAME))
        collectUiState()

        assertNull(uiState().application)
        coVerify(exactly = 0) { mockGetActivityApplicationInfo(any()) }
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(intent())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `simple mode starts an activity`() = runTest {
        createViewModel(intent(target = IntentTarget.RAW, isBroadcast = true))

        viewModel.setIsAdvancedConfiguration(false)

        assertEquals(IntentTarget.START_APP, editedAction().target)
        assertFalse(editedAction().isBroadcast)
    }

    @Test
    fun `advanced mode keeps the sending type`() = runTest {
        createViewModel(intent(target = IntentTarget.START_APP, isBroadcast = false))

        viewModel.setIsAdvancedConfiguration(true)

        assertEquals(IntentTarget.RAW, editedAction().target)
        assertFalse(editedAction().isBroadcast)
    }

    @Test
    fun `same configuration mode does not modify the action`() = runTest {
        createViewModel(intent(target = IntentTarget.RAW, isBroadcast = true))

        viewModel.setIsAdvancedConfiguration(true)

        assertEquals(IntentTarget.RAW, editedAction().target)
        assertTrue(editedAction().isBroadcast)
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

        viewModel.setIsAdvancedConfiguration(true)
        viewModel.setActivitySelected(COMPONENT_NAME)
        viewModel.setSendingType(IntentSendingTypeDropdownItem(isBroadcast = true))
        viewModel.setIntentAction("action")
        viewModel.setIntentFlags(1)
        viewModel.setComponentName(COMPONENT_NAME)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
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
    fun `save keeps the configuration mode and ends the action edition`() = runTest {
        createViewModel(intent(target = IntentTarget.RAW))

        viewModel.saveAction()

        verify { mockPreferencesEditor.putBoolean(any(), true) }
        verify { mockEditionRepository.upsertEditedAction() }
    }

    @Test
    fun `save keeps the simple configuration mode`() = runTest {
        createViewModel(intent(target = IntentTarget.START_APP))

        viewModel.saveAction()

        verify { mockPreferencesEditor.putBoolean(any(), false) }
    }

    @Test
    fun `delete and discard end the action edition without keeping the configuration mode`() = runTest {
        createViewModel(intent())

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }

        verify(exactly = 0) { mockPreferences.edit() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = IntentViewModel(
            context = mockContext,
            editionRepository = mockEditionRepository,
            editAction = EditActionUseCase(mockEditionRepository),
            getActivityApplicationInfo = mockGetActivityApplicationInfo,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): IntentUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedAction(): Intent =
        editedActionStateFlow.value.value as Intent

    private fun intent(
        target: IntentTarget = IntentTarget.START_APP,
        isBroadcast: Boolean = false,
        intentAction: String? = null,
        componentName: ComponentName? = null,
        flags: Int? = null,
        extras: List<IntentExtra<out Any>>? = null,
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
