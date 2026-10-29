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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.overlay

import android.graphics.Point
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.MonitoredViewsManager
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStep
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStepEndCondition
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStepImage
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStepStartCondition
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import androidx.compose.ui.geometry.Rect as ComposeRect

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TutorialSpotlightViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val tutorialStateFlow = MutableStateFlow<TutorialState>(TutorialState.Stopped)
    private val viewPositionFlow = MutableStateFlow(Rect())

    private val mockTutorialRepository: TutorialRepository = mockk {
        every { tutorialState } returns tutorialStateFlow
        every { nextTutorialStep() } just runs
        every { skipToLastTutorialStep() } just runs
    }
    private val mockMonitoredViewsManager: MonitoredViewsManager = mockk {
        every { getViewPosition(VIEW_TYPE) } returns viewPositionFlow
        every { notifyClick(any()) } just runs
    }
    private val mockDisplayConfigManager: DisplayConfigManager = mockk {
        every { displayConfig } returns mockk { every { sizePx } returns Point(1_000, DISPLAY_HEIGHT) }
    }

    private val topDestinationFlow = MutableStateFlow<OverlayDestination?>(null)
    private val mockOverlayBackStack: OverlayBackStack = mockk {
        every { topDestination } returns topDestinationFlow
    }

    private lateinit var viewModel: TutorialSpotlightViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = TutorialSpotlightViewModel(
            tutorialRepository = mockTutorialRepository,
            monitoredViewsManager = mockMonitoredViewsManager,
            displayConfigManager = mockDisplayConfigManager,
            overlayBackStack = mockOverlayBackStack,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is loading without a started tutorial`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        assertEquals(TutorialSpotlightUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `ui state is loading when the current step is not an overlay`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        tutorialStateFlow.value = started(TutorialStep.EndStep(completed = true))

        assertEquals(TutorialSpotlightUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `next button step displays the instructions on top, with the next button`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.NextButton, image = IMAGE))

        assertEquals(
            TutorialSpotlightUiState.Loaded(
                instructionsRes = INSTRUCTIONS_RES,
                image = TutorialInstructionsImageUiState(IMAGE.imageResId, IMAGE.imageDescResId),
                isNextButtonVisible = true,
                target = null,
                isInstructionsInTopHalf = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `monitored view step displays its target`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        viewPositionFlow.value = Rect(10, 20, 30, 40)

        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.MonitoredViewClicked(VIEW_TYPE)))

        assertEquals(
            TutorialSpotlightUiState.Loaded(
                instructionsRes = INSTRUCTIONS_RES,
                image = null,
                isNextButtonVisible = false,
                target = ComposeRect(10f, 20f, 30f, 40f),
                isInstructionsInTopHalf = false,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `instructions are on top for a target in the bottom half`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        viewPositionFlow.value = Rect(10, DISPLAY_HEIGHT - 40, 30, DISPLAY_HEIGHT - 20)

        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.MonitoredViewClicked(VIEW_TYPE)))

        assertEquals(true, viewModel.uiState.loaded().isInstructionsInTopHalf)
    }

    @Test
    fun `target follows the monitored view position`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.MonitoredViewClicked(VIEW_TYPE)))

        viewPositionFlow.value = Rect(50, 60, 70, 80)

        assertEquals(ComposeRect(50f, 60f, 70f, 80f), viewModel.uiState.loaded().target)
    }

    @Test
    fun `no target while the monitored view is not displayed`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.MonitoredViewClicked(VIEW_TYPE)))

        assertEquals(null, viewModel.uiState.loaded().target)
        assertEquals(true, viewModel.uiState.loaded().isInstructionsInTopHalf)
    }

    @Test
    fun `no target for an unknown monitored view`() = runTest(testDispatcher) {
        every { mockMonitoredViewsManager.getViewPosition(VIEW_TYPE) } returns null
        backgroundScope.launch { viewModel.uiState.collect {} }

        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.MonitoredViewClicked(VIEW_TYPE)))

        assertEquals(null, viewModel.uiState.loaded().target)
        assertEquals(false, viewModel.uiState.loaded().isNextButtonVisible)
    }

    @Test
    fun `step is kept displayed until the next one is started`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.NextButton))

        val nextStep = overlayStep(TutorialStepEndCondition.NextButton).copy(contentTextResId = INSTRUCTIONS_RES + 1)
        tutorialStateFlow.value = started(nextStep).copy(isCurrentStepStarted = false)
        assertEquals(INSTRUCTIONS_RES, viewModel.uiState.loaded().instructionsRes)

        tutorialStateFlow.value = started(nextStep)
        assertEquals(INSTRUCTIONS_RES + 1, viewModel.uiState.loaded().instructionsRes)
    }

    @Test
    fun `step is kept displayed once the overlay below changes`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.NextButton))

        topDestinationFlow.value = mockk()
        tutorialStateFlow.value =
            started(overlayStep(TutorialStepEndCondition.NextButton).copy(contentTextResId = INSTRUCTIONS_RES + 1))

        assertEquals(INSTRUCTIONS_RES, viewModel.uiState.loaded().instructionsRes)
    }

    @Test
    fun `next step is requested to the tutorial`() {
        viewModel.toNextStep()

        verify { mockTutorialRepository.nextTutorialStep() }
    }

    @Test
    fun `skip goes to the last tutorial step`() {
        viewModel.skipTutorial()

        verify { mockTutorialRepository.skipToLastTutorialStep() }
    }

    @Test
    fun `target click is notified for the monitored view of the step`() {
        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.MonitoredViewClicked(VIEW_TYPE)))

        viewModel.onTargetClicked()

        verify { mockMonitoredViewsManager.notifyClick(VIEW_TYPE) }
    }

    @Test
    fun `target click is not notified without a monitored view step`() {
        tutorialStateFlow.value = started(overlayStep(TutorialStepEndCondition.NextButton))

        viewModel.onTargetClicked()

        verify(exactly = 0) { mockMonitoredViewsManager.notifyClick(any()) }
    }

    private fun started(step: TutorialStep) =
        TutorialState.Started(
            tutorial = mockk(),
            isCompleted = false,
            isCurrentStepStarted = true,
            currentStep = step,
        )

    private fun overlayStep(endCondition: TutorialStepEndCondition, image: TutorialStepImage? = null) =
        TutorialStep.TutorialOverlay(
            stepStartCondition = TutorialStepStartCondition.Immediate,
            stepEndCondition = endCondition,
            contentTextResId = INSTRUCTIONS_RES,
            image = image,
        )

    private fun StateFlow<TutorialSpotlightUiState>.loaded(): TutorialSpotlightUiState.Loaded =
        value as TutorialSpotlightUiState.Loaded
}

private val VIEW_TYPE = MonitoredViewType.entries.first()
private val IMAGE = TutorialStepImage(imageResId = 12, imageDescResId = 13)
private const val INSTRUCTIONS_RES = 42
private const val DISPLAY_HEIGHT = 2_000
