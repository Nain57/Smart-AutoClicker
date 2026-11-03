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
package com.buzbuz.smartautoclicker.feature.revenue.ui.purchase

import android.app.Activity

import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.feature.revenue.domain.GetProModePurchaseStateUseCase
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PurchaseProModeViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val purchaseStateFlow = MutableStateFlow<ProModePurchaseState>(ProModePurchaseState.Loading)

    private val mockRevenueRepository: IRevenueRepository = mockk(relaxed = true)
    private val mockGetProModePurchaseState: GetProModePurchaseStateUseCase = mockk {
        every { this@mockk.invoke() } returns purchaseStateFlow
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.createViewModel(): PurchaseProModeViewModel =
        PurchaseProModeViewModel(mockRevenueRepository, mockGetProModePurchaseState).also { viewModel ->
            backgroundScope.launch { viewModel.uiState.collect {} }
        }

    @Test
    fun `ui state is the purchase state`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        assertEquals(ProModePurchaseState.Loading, viewModel.uiState.value)

        purchaseStateFlow.value = ProModePurchaseState.Available("4,99 €")
        assertEquals(ProModePurchaseState.Available("4,99 €"), viewModel.uiState.value)

        purchaseStateFlow.value = ProModePurchaseState.Purchased
        assertEquals(ProModePurchaseState.Purchased, viewModel.uiState.value)
    }

    @Test
    fun `billing flow is started from the activity`() = runTest(testDispatcher) {
        val activity: Activity = mockk()

        createViewModel().launchPlayStoreBillingFlow(activity)

        verify { mockRevenueRepository.startPlayStoreBillingUiFlow(activity) }
    }
}
