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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.capture.TakeScreenshotUseCase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CaptureViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk()
    private val mockEditionRepository: EditionRepository = mockk {
        every { editedItemsBuilder } returns mockEditedItemsBuilder
    }
    private val mockTakeScreenshot: TakeScreenshotUseCase = mockk()
    private val mockContext: Context = mockk()

    private val screenshot: Bitmap = Bitmap.createBitmap(SCREENSHOT_WIDTH, SCREENSHOT_HEIGHT, Bitmap.Config.ARGB_8888)

    private lateinit var viewModel: CaptureViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = CaptureViewModel(testDispatcher, mockEditionRepository, mockTakeScreenshot)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `screen is initially selected`() {
        assertEquals(CaptureUiState.ScreenSelection(), viewModel.uiState.value)
    }

    @Test
    fun `menu is hidden while capturing the screen`() = runTest(testDispatcher) {
        val pendingScreenshot = CompletableDeferred<Bitmap?>()
        coEvery { mockTakeScreenshot() } coAnswers { pendingScreenshot.await() }

        viewModel.captureScreen()

        assertEquals(CaptureUiState.Capturing, viewModel.uiState.value)
        pendingScreenshot.complete(screenshot)
    }

    @Test
    fun `area is selected on the screenshot once captured`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns screenshot

        viewModel.captureScreen()

        assertEquals(CaptureUiState.AreaSelection(screenshot), viewModel.uiState.value)
    }

    @Test
    fun `failed capture goes back to the screen selection, until the failure is shown`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns null

        viewModel.captureScreen()
        assertEquals(CaptureUiState.ScreenSelection(isCaptureFailed = true), viewModel.uiState.value)

        viewModel.onCaptureFailureShown()
        assertEquals(CaptureUiState.ScreenSelection(), viewModel.uiState.value)
    }

    @Test
    fun `screen can't be captured again during the area selection`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns screenshot
        viewModel.captureScreen()

        viewModel.captureScreen()

        coVerify(exactly = 1) { mockTakeScreenshot() }
        assertEquals(CaptureUiState.AreaSelection(screenshot), viewModel.uiState.value)
    }

    @Test
    fun `cancel area selection drops the screenshot`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns screenshot
        viewModel.captureScreen()

        viewModel.cancelAreaSelection()

        assertEquals(CaptureUiState.ScreenSelection(), viewModel.uiState.value)
    }

    @Test
    fun `condition is created from the selected part of the screenshot`() = runTest(testDispatcher) {
        val condition = mockk<ScreenCondition.Image>()
        val conditionBitmap = slot<Bitmap>()
        coEvery { mockTakeScreenshot() } returns screenshot
        coEvery {
            mockEditedItemsBuilder.createNewImageCondition(mockContext, SELECTED_AREA, capture(conditionBitmap))
        } returns condition
        viewModel.captureScreen()

        viewModel.createImageCondition(mockContext, SELECTED_AREA)

        assertEquals(CaptureUiState.Created(condition), viewModel.uiState.value)
        assertEquals(SELECTED_AREA.width(), conditionBitmap.captured.width)
        assertEquals(SELECTED_AREA.height(), conditionBitmap.captured.height)
    }

    @Test
    fun `screenshot is kept while the condition is saved`() = runTest(testDispatcher) {
        val pendingCondition = CompletableDeferred<ScreenCondition.Image>()
        coEvery { mockTakeScreenshot() } returns screenshot
        coEvery { mockEditedItemsBuilder.createNewImageCondition(any(), any(), any()) } coAnswers {
            pendingCondition.await()
        }
        viewModel.captureScreen()

        viewModel.createImageCondition(mockContext, SELECTED_AREA)

        assertEquals(CaptureUiState.AreaSelection(screenshot, isSaving = true), viewModel.uiState.value)
        pendingCondition.complete(mockk())
    }

    @Test
    fun `area selection can't be cancelled while the condition is saved`() = runTest(testDispatcher) {
        val pendingCondition = CompletableDeferred<ScreenCondition.Image>()
        coEvery { mockTakeScreenshot() } returns screenshot
        coEvery { mockEditedItemsBuilder.createNewImageCondition(any(), any(), any()) } coAnswers {
            pendingCondition.await()
        }
        viewModel.captureScreen()
        viewModel.createImageCondition(mockContext, SELECTED_AREA)

        viewModel.cancelAreaSelection()
        viewModel.createImageCondition(mockContext, SELECTED_AREA)

        assertEquals(CaptureUiState.AreaSelection(screenshot, isSaving = true), viewModel.uiState.value)
        coVerify(exactly = 1) { mockEditedItemsBuilder.createNewImageCondition(any(), any(), any()) }
        pendingCondition.complete(mockk())
    }

    @Test
    fun `condition can't be created without screenshot`() = runTest(testDispatcher) {
        viewModel.createImageCondition(mockContext, SELECTED_AREA)

        assertEquals(CaptureUiState.ScreenSelection(), viewModel.uiState.value)
        coVerify(exactly = 0) { mockEditedItemsBuilder.createNewImageCondition(any(), any(), any()) }
    }
}

private const val SCREENSHOT_WIDTH = 100
private const val SCREENSHOT_HEIGHT = 200
private val SELECTED_AREA = Rect(10, 20, 40, 70)
