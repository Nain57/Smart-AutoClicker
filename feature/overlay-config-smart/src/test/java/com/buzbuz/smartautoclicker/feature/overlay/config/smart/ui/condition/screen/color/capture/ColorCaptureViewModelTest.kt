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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color.capture

import android.graphics.Bitmap
import android.graphics.Point
import android.os.Build

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.capture.TakeScreenshotUseCase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ColorCaptureViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockTakeScreenshot: TakeScreenshotUseCase = mockk()

    private val screenshot: Bitmap =
        Bitmap.createBitmap(SCREENSHOT_WIDTH, SCREENSHOT_HEIGHT, Bitmap.Config.ARGB_8888).apply {
            setPixel(SCREENSHOT_WIDTH / 2, SCREENSHOT_HEIGHT / 2, CENTER_COLOR)
            setPixel(10, 20, OTHER_COLOR)
            setPixel(SCREENSHOT_WIDTH - 1, 0, CORNER_COLOR)
        }

    private lateinit var viewModel: ColorCaptureViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = ColorCaptureViewModel(mockTakeScreenshot)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `screen is initially selected`() {
        assertEquals(ColorCaptureUiState.ScreenSelection(), viewModel.uiState.value)
    }

    @Test
    fun `menu is hidden while capturing the screen`() = runTest(testDispatcher) {
        val pendingScreenshot = CompletableDeferred<Bitmap?>()
        coEvery { mockTakeScreenshot() } coAnswers { pendingScreenshot.await() }

        viewModel.captureScreen()

        assertEquals(ColorCaptureUiState.Capturing, viewModel.uiState.value)
        pendingScreenshot.complete(screenshot)
    }

    @Test
    fun `center pixel is selected once captured`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns screenshot

        viewModel.captureScreen()

        assertEquals(
            pixelSelection(Point(SCREENSHOT_WIDTH / 2, SCREENSHOT_HEIGHT / 2), CENTER_COLOR, "#112233FF"),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `failed capture goes back to the screen selection, until the failure is shown`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns null

        viewModel.captureScreen()
        assertEquals(ColorCaptureUiState.ScreenSelection(isCaptureFailed = true), viewModel.uiState.value)

        viewModel.onCaptureFailureShown()
        assertEquals(ColorCaptureUiState.ScreenSelection(), viewModel.uiState.value)
    }

    @Test
    fun `screen can't be captured again during the pixel selection`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns screenshot
        viewModel.captureScreen()
        val pixelSelection = viewModel.uiState.value

        viewModel.captureScreen()

        coVerify(exactly = 1) { mockTakeScreenshot() }
        assertSame(pixelSelection, viewModel.uiState.value)
    }

    @Test
    fun `cancel pixel selection drops the screenshot`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns screenshot
        viewModel.captureScreen()

        viewModel.cancelPixelSelection()

        assertEquals(ColorCaptureUiState.ScreenSelection(), viewModel.uiState.value)
    }

    @Test
    fun `selected pixel color is displayed`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns screenshot
        viewModel.captureScreen()

        viewModel.selectPixel(10, 20)

        assertEquals(pixelSelection(Point(10, 20), OTHER_COLOR, "#AABBCCFF"), viewModel.uiState.value)
    }

    @Test
    fun `selected pixel is kept in the screenshot`() = runTest(testDispatcher) {
        coEvery { mockTakeScreenshot() } returns screenshot
        viewModel.captureScreen()

        viewModel.selectPixel(SCREENSHOT_WIDTH + 50, -10)

        assertEquals(
            pixelSelection(Point(SCREENSHOT_WIDTH - 1, 0), CORNER_COLOR, "#00FF00FF"),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `pixel can't be selected without screenshot`() {
        viewModel.selectPixel(10, 20)

        assertEquals(ColorCaptureUiState.ScreenSelection(), viewModel.uiState.value)
    }

    @Test
    fun `failure can't be shown without failed capture`() {
        viewModel.onCaptureFailureShown()

        assertEquals(ColorCaptureUiState.ScreenSelection(), viewModel.uiState.value)
    }

    private fun pixelSelection(pixel: Point, color: Int, colorText: String) =
        ColorCaptureUiState.PixelSelection(
            screenshot = screenshot,
            selectedPixel = pixel,
            selectedColor = color,
            selectedColorText = colorText,
        )
}

private const val SCREENSHOT_WIDTH = 100
private const val SCREENSHOT_HEIGHT = 200
private val CENTER_COLOR = 0xFF112233.toInt()
private val OTHER_COLOR = 0xFFAABBCC.toInt()
private val CORNER_COLOR = 0xFF00FF00.toInt()
