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
package com.buzbuz.smartautoclicker.feature.revenue.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore

import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.PurchaseState

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BillingActivityViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val purchaseStateFlow = MutableStateFlow(PurchaseState.NOT_PURCHASED)
    private val mockRevenueRepository: IRevenueRepository = mockk(relaxed = true) {
        every { purchaseState } returns purchaseStateFlow
    }

    private val viewModelStore = ViewModelStore()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): BillingActivityViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                BillingActivityViewModel(mockRevenueRepository) as T
        }
        return ViewModelProvider(viewModelStore, factory)[BillingActivityViewModel::class.java]
    }

    @Test
    fun `purchases are refreshed on request`() {
        createViewModel().refreshPurchaseState()

        verify(exactly = 1) { mockRevenueRepository.refreshPurchases() }
    }

    @Test
    fun `purchases are not polled while not pending`() = runTest(testDispatcher) {
        createViewModel()

        advanceTimeBy(PENDING_PURCHASE_POLLING_DURATION * 3)

        verify(exactly = 0) { mockRevenueRepository.refreshPurchases() }
    }

    @Test
    fun `purchases are polled while pending`() = runTest(testDispatcher) {
        createViewModel()

        purchaseStateFlow.value = PurchaseState.PENDING
        runCurrent()
        verify(exactly = 1) { mockRevenueRepository.refreshPurchases() }

        advanceTimeBy(PENDING_PURCHASE_POLLING_DURATION)
        runCurrent()
        verify(exactly = 2) { mockRevenueRepository.refreshPurchases() }

        purchaseStateFlow.value = PurchaseState.PURCHASED
        advanceTimeBy(PENDING_PURCHASE_POLLING_DURATION * 3)
        verify(exactly = 2) { mockRevenueRepository.refreshPurchases() }
    }

    @Test
    fun `paywall finished is notified once cleared`() {
        createViewModel()
        verify(exactly = 0) { mockRevenueRepository.notifyPaywallFinished() }

        viewModelStore.clear()

        verify(exactly = 1) { mockRevenueRepository.notifyPaywallFinished() }
    }
}
