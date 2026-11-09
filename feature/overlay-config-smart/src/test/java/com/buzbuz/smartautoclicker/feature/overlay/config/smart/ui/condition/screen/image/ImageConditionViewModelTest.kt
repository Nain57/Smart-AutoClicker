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

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.IN_AREA
import com.buzbuz.smartautoclicker.core.domain.model.WHOLE_SCREEN
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditScreenConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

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
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ImageConditionViewModelTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<ScreenCondition>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()

    private lateinit var viewModel: ImageConditionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingCondition } returns flowOf(true)
        every { mockEditionState.editedScreenConditionState } returns editedConditionStateFlow
        every { mockEditionState.getEditedCondition<ScreenCondition>() } answers { editedConditionStateFlow.value.value }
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
    fun `ui state is null when the edited condition is not an image`() = runTest {
        createViewModel(colorCondition())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `image condition is displayed`() = runTest {
        val condition = imageCondition()
        createViewModel(condition, canBeSaved = true)
        collectUiState()

        assertEquals(
            ImageConditionUiState(
                canBeSaved = true,
                name = CONDITION_NAME,
                nameError = false,
                image = ScreenConditionVisualization.Image(condition),
                shouldBeDetected = true,
                detectionType = EXACT,
                detectionArea = IMAGE_AREA,
                threshold = THRESHOLD,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `detection area is displayed when set`() = runTest {
        createViewModel(imageCondition(detectionType = IN_AREA, detectionArea = DETECTION_AREA))
        collectUiState()

        assertEquals(DETECTION_AREA, uiState().detectionArea)
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(imageCondition())
        collectUiState()

        viewModel.setName("")

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(imageCondition())

        viewModel.setName("New name")

        assertEquals("New name", editedCondition().name)
    }

    @Test
    fun `should be detected is toggled`() = runTest {
        createViewModel(imageCondition())

        viewModel.toggleShouldBeDetected()
        assertFalse(editedCondition().shouldBeDetected)

        viewModel.toggleShouldBeDetected()
        assertTrue(editedCondition().shouldBeDetected)
    }

    @Test
    fun `threshold is updated`() = runTest {
        createViewModel(imageCondition())

        viewModel.setThreshold(12)

        assertEquals(12, editedCondition().threshold)
    }

    @Test
    fun `in area detection defaults to the image area`() = runTest {
        createViewModel(imageCondition())

        viewModel.setDetectionType(IN_AREA)

        assertEquals(IN_AREA, editedCondition().detectionType)
        assertEquals(IMAGE_AREA, editedCondition().detectionArea)
    }

    @Test
    fun `in area detection keeps the existing detection area`() = runTest {
        createViewModel(imageCondition(detectionType = WHOLE_SCREEN, detectionArea = DETECTION_AREA))

        viewModel.setDetectionType(IN_AREA)

        assertEquals(DETECTION_AREA, editedCondition().detectionArea)
    }

    @Test
    fun `other detection types keep no detection area`() = runTest {
        createViewModel(imageCondition())

        viewModel.setDetectionType(WHOLE_SCREEN)

        assertEquals(WHOLE_SCREEN, editedCondition().detectionType)
        assertNull(editedCondition().detectionArea)
    }

    @Test
    fun `detection area is updated`() = runTest {
        createViewModel(imageCondition(detectionType = IN_AREA))

        viewModel.setDetectionArea(DETECTION_AREA)

        assertEquals(DETECTION_AREA, editedCondition().detectionArea)
    }

    @Test
    fun `detection area is kept on the screen and enlarged to the image size`() = runTest {
        createViewModel(imageCondition(detectionType = IN_AREA))

        viewModel.setDetectionArea(Rect(-10, -20, 5, 5))

        assertEquals(Rect(0, 0, IMAGE_AREA.width(), IMAGE_AREA.height()), editedCondition().detectionArea)
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(imageCondition())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setThreshold(12)

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `condition referenced by actions is detected`() = runTest {
        createViewModel(imageCondition())

        every { mockEditionState.isEditedConditionReferencedByAction() } returns true
        assertTrue(viewModel.isConditionRelatedToClick())

        every { mockEditionState.isEditedConditionReferencedByAction() } returns false
        assertFalse(viewModel.isConditionRelatedToClick())
    }

    @Test
    fun `save, delete and discard end the condition edition`() = runTest {
        createViewModel(imageCondition())

        viewModel.saveCondition()
        verify { mockEditionRepository.upsertEditedCondition() }

        viewModel.deleteCondition()
        verify { mockEditionRepository.deleteEditedCondition() }

        viewModel.discardCondition()
        verify { mockEditionRepository.stopConditionEdition() }
    }

    @Test
    fun `condition bitmap is loaded by the use case`() = runTest {
        val condition = imageCondition()
        val bitmap = mockk<Bitmap>()
        coEvery { mockGetImageConditionBitmap(condition) } returns bitmap
        createViewModel(condition)

        assertSame(bitmap, viewModel.getConditionBitmap(condition))
    }

    private fun createViewModel(editedCondition: ScreenCondition?, canBeSaved: Boolean = false) {
        editedConditionStateFlow.value =
            EditedElementState(editedCondition, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = ImageConditionViewModel(
            editScreenCondition = EditScreenConditionUseCase(mockEditionRepository),
            getImageConditionBitmap = mockGetImageConditionBitmap,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): ImageConditionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedCondition(): ScreenCondition.Image =
        editedConditionStateFlow.value.value as ScreenCondition.Image

    private fun imageCondition(detectionType: Int = EXACT, detectionArea: Rect? = null) = ScreenCondition.Image(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = IMAGE_AREA,
        detectionType = detectionType,
        detectionArea = detectionArea,
    )

    private fun colorCondition() = ScreenCondition.Color(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        color = 0xFFFF0000.toInt(),
        detectionArea = Rect(0, 0, 1, 1),
    )
}

private val EVENT_ID = Identifier(id = 2L)
private val IMAGE_AREA = Rect(10, 20, 60, 100)
private val DETECTION_AREA = Rect(0, 0, 500, 800)
private const val CONDITION_NAME = "Condition"
private const val THRESHOLD = 4
