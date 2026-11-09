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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.getIconRes
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getConditionIconRes

import io.mockk.coEvery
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EventDialogViewModelTest {

    private val editedEventStateFlow = MutableStateFlow(EditedElementState<Event>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()
    private val mockSettingsRepository: SettingsRepository = mockk()
    private val mockTutorialRepository: TutorialRepository = mockk()

    private lateinit var context: Context
    private lateinit var viewModel: EventDialogViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingEvent } returns flowOf(true)
        every { mockEditionState.editedEventState } returns editedEventStateFlow
        every { mockEditionState.getEditedEvent() } answers { editedEventStateFlow.value.value }
        every { mockEditionRepository.updateEditedEvent(any()) } answers {
            editedEventStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no event is edited`() = runTest {
        createViewModel(editedEvent = null)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `screen event is displayed with its conditions and actions`() = runTest {
        val event = screenEvent(conditions = listOf(colorCondition()), actions = listOf(pauseAction()))
        createViewModel(event, canBeSaved = true)
        collectUiState()

        assertEquals(
            EventDialogUiState.Screen(
                canBeSaved = true,
                name = EVENT_NAME,
                nameError = false,
                enabledOnStart = true,
                conditionOperator = AND,
                actions = listOf(EventChildUiItem(icon = pauseAction().getIconRes(), name = "Pause", isInError = false)),
                conditions = listOf(
                    ScreenConditionUiItem(
                        id = COLOR_CONDITION_ID,
                        name = CONDITION_NAME,
                        shouldBeDetectedIcon = R.drawable.ds_ic_confirm,
                        detectionTypeIcon = null,
                        thresholdText = context.getString(R.string.item_image_condition_desc_threshold, THRESHOLD),
                        visualization = ScreenConditionVisualization.Color(COLOR),
                        isInError = false,
                    ),
                ),
                keepDetecting = false,
                cooldown = CooldownUiState(isEnabled = false, value = "0", unit = TimeUnitDropdownItem.Milliseconds),
                canTryEvent = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `image condition is displayed with its detection type and bitmap`() = runTest {
        val condition = imageCondition()
        createViewModel(screenEvent(conditions = listOf(condition)))
        collectUiState()

        val item = screenUiState().conditions.single()
        assertEquals(R.drawable.ic_detect_exact, item.detectionTypeIcon)
        assertEquals(ScreenConditionVisualization.Image(condition), item.visualization)
    }

    @Test
    fun `incomplete children are displayed in error`() = runTest {
        val incompletePause = pauseAction().copy(pauseDuration = null)
        createViewModel(screenEvent(actions = listOf(incompletePause)))
        collectUiState()

        assertEquals(listOf(EventChildUiItem(incompletePause.getIconRes(), name = "Pause", isInError = true)), screenUiState().actions)
        assertFalse(screenUiState().canTryEvent)
    }

    @Test
    fun `trigger event is displayed with its conditions and actions`() = runTest {
        val condition = timerCondition()
        val event = triggerEvent(conditions = listOf(condition), actions = listOf(pauseAction()))
        createViewModel(event)
        collectUiState()

        assertEquals(
            EventDialogUiState.Trigger(
                canBeSaved = false,
                name = EVENT_NAME,
                nameError = false,
                enabledOnStart = true,
                conditionOperator = OR,
                actions = listOf(EventChildUiItem(icon = pauseAction().getIconRes(), name = "Pause", isInError = false)),
                conditions = listOf(EventChildUiItem(icon = condition.getConditionIconRes(), name = CONDITION_NAME, isInError = false)),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(screenEvent())
        collectUiState()

        viewModel.setEventName("")

        assertEquals("", screenUiState().name)
        assertTrue(screenUiState().nameError)
    }

    @Test
    fun `set name updates the edited event`() = runTest {
        createViewModel(screenEvent())

        viewModel.setEventName("New name")

        assertEquals("New name", editedEvent().name)
    }

    @Test
    fun `set condition operator updates the edited event`() = runTest {
        createViewModel(screenEvent())

        viewModel.setConditionOperator(OR)

        assertEquals(OR, editedEvent().conditionOperator)
    }

    @Test
    fun `toggle event state inverts enabled on start`() = runTest {
        createViewModel(triggerEvent())

        viewModel.toggleEventState()

        assertFalse(editedEvent().enabledOnStart)
    }

    @Test
    fun `toggle keep detecting inverts it for a screen event`() = runTest {
        createViewModel(screenEvent())

        viewModel.toggleKeepDetectingState()

        assertTrue((editedEvent() as ScreenEvent).keepDetecting)
    }

    @Test
    fun `screen event properties are ignored for a trigger event`() = runTest {
        val event = triggerEvent()
        createViewModel(event)

        viewModel.toggleKeepDetectingState()
        viewModel.toggleCooldownState()
        viewModel.setCooldownValue("5")

        assertEquals(event, editedEvent())
    }

    @Test
    fun `enabling the cooldown sets the default cooldown in milliseconds`() = runTest {
        createViewModel(screenEvent(cooldownMs = 0L))
        collectUiState()

        viewModel.toggleCooldownState()

        assertEquals(100L, (editedEvent() as ScreenEvent).cooldownMs)
        assertEquals(
            CooldownUiState(isEnabled = true, value = "100", unit = TimeUnitDropdownItem.Milliseconds),
            screenUiState().cooldown,
        )
    }

    @Test
    fun `disabling the cooldown resets it`() = runTest {
        createViewModel(screenEvent(cooldownMs = 5_000L))
        collectUiState()

        viewModel.toggleCooldownState()

        assertEquals(0L, (editedEvent() as ScreenEvent).cooldownMs)
        assertFalse(screenUiState().cooldown.isEnabled)
    }

    @Test
    fun `enabling the cooldown again restores the last value and its unit`() = runTest {
        createViewModel(screenEvent(cooldownMs = 0L))
        collectUiState()
        viewModel.toggleCooldownState()
        viewModel.setCooldownTimeUnit(TimeUnitDropdownItem.Minutes)
        viewModel.setCooldownValue("2")

        viewModel.toggleCooldownState()
        viewModel.setCooldownTimeUnit(TimeUnitDropdownItem.Seconds)
        viewModel.toggleCooldownState()

        assertEquals(120_000L, (editedEvent() as ScreenEvent).cooldownMs)
        assertEquals(
            CooldownUiState(isEnabled = true, value = "2", unit = TimeUnitDropdownItem.Minutes),
            screenUiState().cooldown,
        )
    }

    @Test
    fun `initial cooldown unit is deduced from the cooldown`() = runTest {
        createViewModel(screenEvent(cooldownMs = 120_000L))
        collectUiState()

        assertEquals(
            CooldownUiState(isEnabled = true, value = "2", unit = TimeUnitDropdownItem.Minutes),
            screenUiState().cooldown,
        )
    }

    @Test
    fun `cooldown in hours is displayed in minutes`() = runTest {
        createViewModel(screenEvent(cooldownMs = 7_200_000L))
        collectUiState()

        assertEquals(
            CooldownUiState(isEnabled = true, value = "120", unit = TimeUnitDropdownItem.Minutes),
            screenUiState().cooldown,
        )
    }

    @Test
    fun `cooldown value is converted from the selected unit`() = runTest {
        createViewModel(screenEvent(cooldownMs = 100L))
        collectUiState()

        viewModel.setCooldownTimeUnit(TimeUnitDropdownItem.Seconds)
        viewModel.setCooldownValue("3")

        assertEquals(3_000L, (editedEvent() as ScreenEvent).cooldownMs)
        assertEquals("3", screenUiState().cooldown.value)
    }

    @Test
    fun `invalid cooldown values are ignored`() = runTest {
        createViewModel(screenEvent(cooldownMs = 100L))

        viewModel.setCooldownValue("")
        viewModel.setCooldownValue("0")
        viewModel.setCooldownValue("abc")

        assertEquals(100L, (editedEvent() as ScreenEvent).cooldownMs)
    }

    @Test
    fun `changing the cooldown unit doesn't change the cooldown`() = runTest {
        createViewModel(screenEvent(cooldownMs = 5_000L))
        collectUiState()

        viewModel.setCooldownTimeUnit(TimeUnitDropdownItem.Milliseconds)

        assertEquals(5_000L, (editedEvent() as ScreenEvent).cooldownMs)
        assertEquals("5000", screenUiState().cooldown.value)
    }

    @Test
    fun `unsaved modifications follow the edited event state`() = runTest {
        createViewModel(screenEvent())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setEventName("Modified")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the event edition`() = runTest {
        createViewModel(screenEvent())

        viewModel.saveEvent()
        viewModel.deleteEvent()
        viewModel.discardEvent()

        verify(exactly = 1) { mockEditionRepository.upsertEditedEvent() }
        verify(exactly = 1) { mockEditionRepository.deleteEditedEvent() }
        verify(exactly = 1) { mockEditionRepository.stopEventEdition() }
    }

    @Test
    fun `related actions are read from the edition state`() = runTest {
        every { mockEditionState.isEditedEventReferencedByAction() } returns true
        createViewModel(screenEvent())

        assertTrue(viewModel.isEventHaveRelatedActions())
    }

    @Test
    fun `legacy action ui is disabled while a tutorial is running`() = runTest {
        every { mockSettingsRepository.isLegacyActionUiEnabled() } returns true
        createViewModel(screenEvent())

        every { mockTutorialRepository.isTutorialStarted() } returns false
        assertTrue(viewModel.isLegacyActionUiEnabled())

        every { mockTutorialRepository.isTutorialStarted() } returns true
        assertFalse(viewModel.isLegacyActionUiEnabled())
    }

    @Test
    fun `try info is only available for a screen event`() = runTest {
        val scenario = mockk<Scenario>()
        every { mockEditionState.getScenario() } returns scenario

        val event = screenEvent()
        createViewModel(event)
        assertEquals(scenario to event, viewModel.getTryInfo())

        editedEventStateFlow.value = EditedElementState(triggerEvent(), hasChanged = false, canBeSaved = false)
        assertNull(viewModel.getTryInfo())
    }

    @Test
    fun `condition bitmap is loaded by the use case`() = runTest {
        val condition = imageCondition()
        val bitmap = mockk<Bitmap>()
        coEvery { mockGetImageConditionBitmap(condition) } returns bitmap
        createViewModel(screenEvent(conditions = listOf(condition)))

        assertSame(bitmap, viewModel.getConditionBitmap(condition))
    }

    private fun createViewModel(editedEvent: Event?, canBeSaved: Boolean = false) {
        editedEventStateFlow.value = EditedElementState(editedEvent, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = EventDialogViewModel(
            getScreenConditionUiItem = GetScreenConditionUiItemUseCase(context),
            getImageConditionBitmap = mockGetImageConditionBitmap,
            editionRepository = mockEditionRepository,
            settingsRepository = mockSettingsRepository,
            tutorialRepository = mockTutorialRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun screenUiState(): EventDialogUiState.Screen =
        viewModel.uiState.value as EventDialogUiState.Screen

    private fun editedEvent(): Event =
        editedEventStateFlow.value.value!!

    private fun screenEvent(
        conditions: List<ScreenCondition> = listOf(colorCondition()),
        actions: List<Pause> = listOf(pauseAction()),
        cooldownMs: Long = 0L,
    ) = ScreenEvent(
        id = EVENT_ID,
        scenarioId = SCENARIO_ID,
        name = EVENT_NAME,
        conditionOperator = AND,
        actions = actions,
        conditions = conditions,
        priority = 0,
        keepDetecting = false,
        cooldownMs = cooldownMs,
    )

    private fun triggerEvent(
        conditions: List<TriggerCondition> = listOf(timerCondition()),
        actions: List<Pause> = listOf(pauseAction()),
    ) = TriggerEvent(
        id = EVENT_ID,
        scenarioId = SCENARIO_ID,
        name = EVENT_NAME,
        conditionOperator = OR,
        actions = actions,
        conditions = conditions,
    )

    private fun colorCondition() = ScreenCondition.Color(
        id = COLOR_CONDITION_ID,
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        color = COLOR,
        detectionArea = Rect(0, 0, 10, 10),
    )

    private fun imageCondition() = ScreenCondition.Image(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )

    private fun timerCondition() = TriggerCondition.OnTimerReached(
        id = Identifier(id = 4L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        durationMs = 1_000L,
        restartWhenReached = false,
    )

    private fun pauseAction() = Pause(
        id = Identifier(id = 5L),
        eventId = EVENT_ID,
        name = "Pause",
        priority = 0,
        pauseDuration = 500L,
    )
}

private val SCENARIO_ID = Identifier(id = 1L)
private val EVENT_ID = Identifier(id = 2L)
private val COLOR_CONDITION_ID = Identifier(id = 6L)
private const val EVENT_NAME = "Event"
private const val CONDITION_NAME = "Condition"
private const val THRESHOLD = 4
private const val COLOR = 0xFFFF0000.toInt()
