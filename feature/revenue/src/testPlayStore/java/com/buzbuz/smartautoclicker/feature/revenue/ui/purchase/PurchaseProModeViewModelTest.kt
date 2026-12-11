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
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus
import com.buzbuz.smartautoclicker.feature.revenue.domain.GetProModePurchaseStateUseCase
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.CompletableDeferred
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
    private val proStatusFlow = MutableStateFlow<ProStatus>(OWNED_NOT_DELIVERED)

    private val mockRevenueRepository: IRevenueRepository = mockk(relaxed = true) {
        every { proStatus } returns proStatusFlow
    }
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

    private fun mockCheckPurchasesAgain(isAnswered: Boolean, statusAfterCheck: ProStatus) {
        coEvery { mockRevenueRepository.checkPurchasesAgain() } answers {
            proStatusFlow.value = statusAfterCheck
            isAnswered
        }
    }

    @Test
    fun `ui state is the purchase state`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        assertEquals(
            PurchaseProModeUiState(ProModePurchaseState.Loading, PurchaseCheckState.IDLE),
            viewModel.uiState.value,
        )

        purchaseStateFlow.value = ProModePurchaseState.Available("4,99 €")
        assertEquals(ProModePurchaseState.Available("4,99 €"), viewModel.uiState.value.purchase)

        val ownedNotDelivered = ProModePurchaseState.OwnedNotDelivered(isInstalledFromPlay = true)
        purchaseStateFlow.value = ownedNotDelivered
        assertEquals(ownedNotDelivered, viewModel.uiState.value.purchase)

        purchaseStateFlow.value = ProModePurchaseState.Purchased
        assertEquals(ProModePurchaseState.Purchased, viewModel.uiState.value.purchase)
    }

    @Test
    fun `billing flow is started from the activity`() = runTest(testDispatcher) {
        val activity: Activity = mockk()

        createViewModel().launchPlayStoreBillingFlow(activity)

        verify { mockRevenueRepository.startPlayStoreBillingUiFlow(activity) }
    }

    @Test
    fun `check again shows progress, then idle once delivered`() = runTest(testDispatcher) {
        val playAnswer = CompletableDeferred<Boolean>()
        coEvery { mockRevenueRepository.checkPurchasesAgain() } coAnswers {
            playAnswer.await().also { proStatusFlow.value = ProStatus.Verified(PURCHASE) }
        }
        val viewModel = createViewModel()

        viewModel.checkPurchasesAgain()
        assertEquals(PurchaseCheckState.CHECKING, viewModel.uiState.value.check)

        playAnswer.complete(true)
        assertEquals(PurchaseCheckState.IDLE, viewModel.uiState.value.check)
    }

    @Test
    fun `check again is not started twice`() = runTest(testDispatcher) {
        val playAnswer = CompletableDeferred<Boolean>()
        coEvery { mockRevenueRepository.checkPurchasesAgain() } coAnswers { playAnswer.await() }
        val viewModel = createViewModel()

        viewModel.checkPurchasesAgain()
        viewModel.checkPurchasesAgain()
        playAnswer.complete(true)

        coVerify(exactly = 1) { mockRevenueRepository.checkPurchasesAgain() }
    }

    @Test
    fun `check again without answer from Play`() = runTest(testDispatcher) {
        mockCheckPurchasesAgain(isAnswered = false, statusAfterCheck = OWNED_NOT_DELIVERED)
        val viewModel = createViewModel()

        viewModel.checkPurchasesAgain()

        assertEquals(PurchaseCheckState.PLAY_UNREACHABLE, viewModel.uiState.value.check)
    }

    @Test
    fun `check again still not delivered`() = runTest(testDispatcher) {
        mockCheckPurchasesAgain(isAnswered = true, statusAfterCheck = OWNED_NOT_DELIVERED)
        val viewModel = createViewModel()

        viewModel.checkPurchasesAgain()

        assertEquals(PurchaseCheckState.STILL_NOT_DELIVERED, viewModel.uiState.value.check)
    }

    @Test
    fun `check result is cleared when the pro status changes`() = runTest(testDispatcher) {
        mockCheckPurchasesAgain(isAnswered = false, statusAfterCheck = OWNED_NOT_DELIVERED)
        val viewModel = createViewModel()
        viewModel.checkPurchasesAgain()

        proStatusFlow.value = ProStatus.NotPurchased(price = "4,99 €")
        assertEquals(PurchaseCheckState.IDLE, viewModel.uiState.value.check)

        proStatusFlow.value = OWNED_NOT_DELIVERED
        assertEquals(PurchaseCheckState.IDLE, viewModel.uiState.value.check)
    }
}

private val OWNED_NOT_DELIVERED = ProStatus.OwnedNotDelivered(isInstalledFromPlay = true)
private val PURCHASE = ProPurchase(orderId = "GPA.1234", purchaseTimeMs = 1_760_000_000_000)
