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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.selection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

import io.mockk.coEvery
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class ScreenConditionSelectionViewModelTest {

    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()

    private lateinit var context: Context
    private lateinit var viewModel: ScreenConditionSelectionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `no conditions displays an empty list`() {
        createViewModel(emptyList())

        assertTrue(viewModel.uiState.value.conditions.isEmpty())
    }

    @Test
    fun `conditions are displayed in the given order`() {
        createViewModel(listOf(textCondition(id = 3), imageCondition(id = 1), textCondition(id = 2)))

        assertEquals(
            listOf(3L, 1L, 2L).map { Identifier(id = it) },
            viewModel.uiState.value.conditions.map { it.id },
        )
    }

    @Test
    fun `condition items are created by the use case`() {
        val condition = imageCondition(id = 1)
        createViewModel(listOf(condition))

        assertEquals(
            GetScreenConditionUiItemUseCase(context).invoke(condition),
            viewModel.uiState.value.conditions.single(),
        )
        assertEquals(
            ScreenConditionVisualization.Image(condition),
            viewModel.uiState.value.conditions.single().visualization,
        )
    }

    @Test
    fun `incomplete conditions are displayed in error`() {
        createViewModel(listOf(textCondition(id = 1), textCondition(id = 2, text = "")))

        val conditions = viewModel.uiState.value.conditions
        assertFalse(conditions[0].isInError)
        assertTrue(conditions[1].isInError)
    }

    @Test
    fun `get condition returns the selectable condition with this id`() {
        val selected = textCondition(id = 2)
        createViewModel(listOf(textCondition(id = 1), selected))

        assertSame(selected, viewModel.getCondition(Identifier(id = 2L)))
    }

    @Test
    fun `get condition returns null for an unknown id`() {
        createViewModel(listOf(textCondition(id = 1)))

        assertNull(viewModel.getCondition(Identifier(id = 42L)))
    }

    @Test
    fun `condition bitmap is loaded by the use case`() = runTest {
        val bitmap = mockk<Bitmap>()
        val condition = imageCondition(id = 1)
        coEvery { mockGetImageConditionBitmap(condition) } returns bitmap
        createViewModel(listOf(condition))

        assertSame(bitmap, viewModel.getConditionBitmap(condition))
    }

    private fun createViewModel(conditions: List<ScreenCondition>) {
        viewModel = ScreenConditionSelectionViewModel(
            destination = ScreenConditionSelectionDestination(conditions = conditions, onConditionSelected = {}),
            getImageConditionBitmap = mockGetImageConditionBitmap,
            getScreenConditionUiItem = GetScreenConditionUiItemUseCase(context),
        )
    }

    private fun imageCondition(id: Long) = ScreenCondition.Image(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Image $id",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = IMAGE_AREA,
        detectionType = EXACT,
    )

    private fun textCondition(id: Long, text: String = TEXT) = ScreenCondition.Text(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Text $id",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        text = text,
        detectionArea = TEXT_AREA,
        alphabet = OCRAlphabet.LATIN,
    )
}

private val EVENT_ID = Identifier(id = 1L)
private val IMAGE_AREA = Rect(10, 20, 50, 40)
private val TEXT_AREA = Rect(0, 100, 400, 200)
private const val THRESHOLD = 4
private const val TEXT = "Victory"
