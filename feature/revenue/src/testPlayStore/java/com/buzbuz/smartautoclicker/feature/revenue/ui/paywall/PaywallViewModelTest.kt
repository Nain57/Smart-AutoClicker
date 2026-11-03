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
package com.buzbuz.smartautoclicker.feature.revenue.ui.paywall

import android.app.Activity
import android.content.Context

import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.TRIAL_SESSION_DURATION_DURATION
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.AdState
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.UserBillingState
import com.buzbuz.smartautoclicker.feature.revenue.domain.GetProModePurchaseStateUseCase
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState

import io.mockk.coEvery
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
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class PaywallViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val userBillingStateFlow = MutableStateFlow(UserBillingState.AD_REQUESTED)
    private val adsStateFlow = MutableStateFlow(AdState.READY)
    private val trialAvailableFlow = MutableStateFlow(true)
    private val purchaseStateFlow = MutableStateFlow<ProModePurchaseState>(ProModePurchaseState.Available(PRICE))

    private val mockRevenueRepository: IRevenueRepository = mockk(relaxed = true) {
        every { userBillingState } returns userBillingStateFlow
        every { adsState } returns adsStateFlow
        every { trialAvailable } returns trialAvailableFlow
        coEvery { refreshUnsettledPurchases() } returns Unit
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

    private fun TestScope.createViewModel(): PaywallViewModel =
        PaywallViewModel(mockRevenueRepository, mockGetProModePurchaseState).also { viewModel ->
            backgroundScope.launch { viewModel.uiState.collect {} }
        }

    private fun notPurchased(
        trialEnabled: Boolean = true,
        ad: AdButtonUiState = AdButtonUiState.READY,
        purchase: ProModePurchaseState = ProModePurchaseState.Available(PRICE),
    ) = PaywallUiState.NotPurchased(
        trial = TrialButtonUiState(
            durationMinutes = TRIAL_SESSION_DURATION_DURATION.inWholeMinutes.toInt(),
            enabled = trialEnabled,
        ),
        ad = ad,
        purchase = purchase,
    )

    @Test
    fun `loading until the purchases are settled`() = runTest(testDispatcher) {
        val settled = CompletableDeferred<Unit>()
        coEvery { mockRevenueRepository.refreshUnsettledPurchases() } coAnswers { settled.await() }
        val viewModel = createViewModel()

        assertEquals(PaywallUiState.Loading, viewModel.uiState.value)

        settled.complete(Unit)
        assertEquals(notPurchased(), viewModel.uiState.value)
    }

    @Test
    fun `finished when the ad isn't requested once settled`() = runTest(testDispatcher) {
        userBillingStateFlow.value = UserBillingState.PURCHASED

        assertEquals(PaywallUiState.Finished, createViewModel().uiState.value)
    }

    @Test
    fun `purchased`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        purchaseStateFlow.value = ProModePurchaseState.Purchased

        assertEquals(PaywallUiState.Purchased, viewModel.uiState.value)
    }

    @Test
    fun `purchase state is forwarded to the buy button`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        purchaseStateFlow.value = ProModePurchaseState.Pending

        assertEquals(notPurchased(purchase = ProModePurchaseState.Pending), viewModel.uiState.value)
    }

    @Test
    fun `trial button disabled when the trial is not available`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        trialAvailableFlow.value = false

        assertEquals(notPurchased(trialEnabled = false), viewModel.uiState.value)
    }

    @Test
    fun `ad button states`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        mapOf(
            AdState.NOT_INITIALIZED to AdButtonUiState.ERROR,
            AdState.INITIALIZED to AdButtonUiState.LOADING,
            AdState.LOADING to AdButtonUiState.LOADING,
            AdState.READY to AdButtonUiState.READY,
            AdState.ERROR to AdButtonUiState.READY,
        ).forEach { (adState, expected) ->
            adsStateFlow.value = adState
            assertEquals("For $adState", notPurchased(ad = expected), viewModel.uiState.value)
        }
    }

    @Test
    fun `loading while the ad is showing`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        adsStateFlow.value = AdState.SHOWING

        assertEquals(PaywallUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `finished a moment after the ad is watched`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        adsStateFlow.value = AdState.VALIDATED
        assertEquals(PaywallUiState.AdWatched, viewModel.uiState.value)

        advanceTimeBy(999.milliseconds)
        assertEquals(PaywallUiState.AdWatched, viewModel.uiState.value)

        advanceTimeBy(2.milliseconds)
        assertEquals(PaywallUiState.Finished, viewModel.uiState.value)
    }

    @Test
    fun `finished once the trial is requested`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.requestTrial()

        verify { mockRevenueRepository.requestTrial() }
        assertEquals(PaywallUiState.Finished, viewModel.uiState.value)
    }

    @Test
    fun `ad loading is forwarded to the repository`() = runTest(testDispatcher) {
        val context: Context = mockk()

        createViewModel().loadAdIfNeeded(context)

        verify { mockRevenueRepository.loadAdIfNeeded(context) }
    }

    @Test
    fun `ad is shown from the activity`() = runTest(testDispatcher) {
        val activity: Activity = mockk()

        createViewModel().showAd(activity)

        verify { mockRevenueRepository.showAd(activity) }
    }

    @Test
    fun `billing flow is started from the activity`() = runTest(testDispatcher) {
        val activity: Activity = mockk()

        createViewModel().launchPlayStoreBillingFlow(activity)

        verify { mockRevenueRepository.startPlayStoreBillingUiFlow(activity) }
    }
}

private const val PRICE = "4,99 €"
