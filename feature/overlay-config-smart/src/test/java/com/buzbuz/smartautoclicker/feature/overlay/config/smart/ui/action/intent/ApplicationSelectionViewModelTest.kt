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
import android.graphics.drawable.Drawable
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.intents.application.AndroidApplicationInfo
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent.GetLauncherApplicationsInfoUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.applications.ApplicationSelectionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.applications.ApplicationSelectionViewModel

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ApplicationSelectionViewModelTest {

    private val mockGetLauncherApplicationsInfo: GetLauncherApplicationsInfoUseCase = mockk()

    private lateinit var viewModel: ApplicationSelectionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while loading`() = runTest {
        val applications = CompletableDeferred<List<AndroidApplicationInfo>>()
        coEvery { mockGetLauncherApplicationsInfo() } coAnswers { applications.await() }
        viewModel = ApplicationSelectionViewModel(mockGetLauncherApplicationsInfo)

        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `launcher applications are displayed`() = runTest {
        val applications = listOf(
            AndroidApplicationInfo(ComponentName("com.a", "com.a.Main"), "Agenda", mockk<Drawable>()),
            AndroidApplicationInfo(ComponentName("com.b", "com.b.Main"), "Browser", mockk<Drawable>()),
        )
        coEvery { mockGetLauncherApplicationsInfo() } returns applications
        viewModel = ApplicationSelectionViewModel(mockGetLauncherApplicationsInfo)

        collectUiState()

        assertEquals(ApplicationSelectionUiState(applications = applications), viewModel.uiState.value)
    }

    @Test
    fun `applications are not loaded without subscribers`() = runTest {
        coEvery { mockGetLauncherApplicationsInfo() } returns emptyList()

        viewModel = ApplicationSelectionViewModel(mockGetLauncherApplicationsInfo)

        coVerify(exactly = 0) { mockGetLauncherApplicationsInfo() }
        assertNull(viewModel.uiState.value)
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }
}
