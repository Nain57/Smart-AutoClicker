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
package com.buzbuz.smartautoclicker.core.common.quality.ui

import androidx.lifecycle.ViewModelStore

import com.buzbuz.smartautoclicker.core.common.quality.domain.QualityRepository

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccessibilityTroubleshootingViewModelTest {

    private val isDialogVisible = MutableStateFlow(false)
    private val mockQualityRepository: QualityRepository = mockk {
        every { isTroubleshootingDialogVisible } returns isDialogVisible
        every { onTroubleshootingDialogClosed() } just runs
        every { onTroubleshootingDialogHostCleared() } just runs
    }

    private lateinit var viewModel: AccessibilityTroubleshootingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = AccessibilityTroubleshootingViewModel(mockQualityRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `dialog is hidden when no flow is running`() {
        assertEquals(AccessibilityTroubleshootingUiState.Hidden, viewModel.uiState.value)
    }

    @Test
    fun `dialog is visible when a flow is running`() {
        isDialogVisible.value = true

        assertEquals(AccessibilityTroubleshootingUiState.Visible, viewModel.uiState.value)
    }

    @Test
    fun `dialog is hidden once the flow is over`() {
        isDialogVisible.value = true
        isDialogVisible.value = false

        assertEquals(AccessibilityTroubleshootingUiState.Hidden, viewModel.uiState.value)
    }

    @Test
    fun `closing the dialog notifies the repository`() {
        viewModel.onDialogClosed()

        verify(exactly = 1) { mockQualityRepository.onTroubleshootingDialogClosed() }
    }

    @Test
    fun `clearing the view model notifies the repository`() {
        ViewModelStore().apply {
            put("viewModel", viewModel)
            clear()
        }

        verify(exactly = 1) { mockQualityRepository.onTroubleshootingDialogHostCleared() }
    }
}
