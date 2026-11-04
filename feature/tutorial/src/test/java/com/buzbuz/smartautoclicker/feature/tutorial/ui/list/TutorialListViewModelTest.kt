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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.list

import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.lifecycle.SavedStateHandle

import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityServiceConnection
import com.buzbuz.smartautoclicker.core.common.permissions.domain.usecase.RequestServicePermissionsUseCase
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.Tutorial
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.domain.GetTutorialCategoryUseCase
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialCategory
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialCategoryUiState
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialItem

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TutorialListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val categoryUiStateFlow = MutableStateFlow<TutorialCategoryUiState>(TutorialCategoryUiState.Loading)

    private val mockServiceConnection: LocalAccessibilityServiceConnection = mockk()
    private val mockRequestServicePermissions: RequestServicePermissionsUseCase = mockk()
    private val mockTutorialRepository: TutorialRepository = mockk()
    private val mockGetTutorialCategory: GetTutorialCategoryUseCase = mockk {
        every { this@mockk.invoke(CATEGORY) } returns categoryUiStateFlow
    }

    private lateinit var viewModel: TutorialListViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = TutorialListViewModel(
            savedStateHandle = SavedStateHandle(mapOf("categoryType" to CATEGORY)),
            accessibilityServiceConnection = mockServiceConnection,
            requestServicePermissions = mockRequestServicePermissions,
            tutorialRepository = mockTutorialRepository,
            getTutorialCategoryUseCase = mockGetTutorialCategory,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is initially loading`() {
        assertEquals(TutorialCategoryUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `ui state is the content of the category`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        val loaded = TutorialCategoryUiState.Loaded(categoryNameRes = R.string.tutorial_category_basics_name, items = emptyList())
        categoryUiStateFlow.value = loaded

        assertEquals(loaded, viewModel.uiState.value)
        verify { mockGetTutorialCategory(CATEGORY) }
    }

    @Test
    fun `permission flow is started from the activity`() {
        val activity: ComponentActivity = mockk()
        val onAllGranted: () -> Unit = {}
        every { mockRequestServicePermissions(any(), any(), any(), any()) } just runs

        viewModel.startPermissionFlowIfNeeded(activity, onAllGranted)

        verify { mockRequestServicePermissions(activity, any(), onAllGranted, null) }
    }

    @Test
    fun `permission flow uses the accessibility service state`() {
        val isServiceRunning = slot<() -> Boolean>()
        every { mockRequestServicePermissions(any(), capture(isServiceRunning), any(), any()) } just runs
        viewModel.startPermissionFlowIfNeeded(mockk(), onAllGranted = {})

        every { mockServiceConnection.isServiceStarted() } returns true
        assertTrue(isServiceRunning.captured())

        every { mockServiceConnection.isServiceStarted() } returns false
        assertFalse(isServiceRunning.captured())
    }

    @Test
    fun `start tutorial with the tutorial of the type and the projection result`() {
        val tutorial = slot<Tutorial>()
        val projectionData: Intent = mockk()
        every { mockTutorialRepository.startTutorial(capture(tutorial), any(), any()) } just runs

        viewModel.startTutorial(TutorialItem.Type.COLOR_CONDITION, PROJECTION_RESULT_CODE, projectionData)

        assertEquals(TutorialItem.Type.COLOR_CONDITION.toTutorialId(), tutorial.captured.info.id)
        verify { mockTutorialRepository.startTutorial(any(), PROJECTION_RESULT_CODE, projectionData) }
    }

    @Test
    fun `stop tutorial`() {
        every { mockTutorialRepository.stopTutorial() } just runs

        viewModel.stopTutorial()

        verify { mockTutorialRepository.stopTutorial() }
    }
}

private val CATEGORY = TutorialCategory.Type.BASICS
private const val PROJECTION_RESULT_CODE = -1
