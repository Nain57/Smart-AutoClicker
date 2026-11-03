/*
 * Copyright (C) 2024 Kevin Buzeau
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.TRIAL_SESSION_DURATION_DURATION
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.AdState
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.UserBillingState
import com.buzbuz.smartautoclicker.feature.revenue.domain.GetProModePurchaseStateUseCase
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class PaywallViewModel @Inject constructor(
    private val revenueRepository: IRevenueRepository,
    getProModePurchaseState: GetProModePurchaseStateUseCase,
) : ViewModel() {

    /** Google Play may not have answered the purchases query yet, the user might be pro already. */
    private val isPurchaseStateSettled: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val isTrialRequested: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private val paywallState: Flow<PaywallUiState> = combine(
        getProModePurchaseState(),
        revenueRepository.adsState,
        revenueRepository.trialAvailable,
    ) { purchaseState, adsState, isTrialAvailable ->
        when {
            purchaseState == ProModePurchaseState.Purchased -> PaywallUiState.Purchased
            adsState == AdState.SHOWING -> PaywallUiState.Loading
            adsState == AdState.VALIDATED -> PaywallUiState.AdWatched
            else -> PaywallUiState.NotPurchased(
                trial = TrialButtonUiState(
                    durationMinutes = TRIAL_SESSION_DURATION_DURATION.inWholeMinutes.toInt(),
                    enabled = isTrialAvailable,
                ),
                ad = adsState.toAdButtonUiState(),
                purchase = purchaseState,
            )
        }
    }.transformLatest { state ->
        emit(state)
        if (state == PaywallUiState.AdWatched) {
            delay(AD_WATCHED_DISPLAY_DURATION)
            emit(PaywallUiState.Finished)
        }
    }

    val uiState: StateFlow<PaywallUiState> =
        combine(isPurchaseStateSettled, isTrialRequested, ::Pair)
            .flatMapLatest { (isSettled, isTrialRequested) ->
                when {
                    isTrialRequested -> flowOf(PaywallUiState.Finished)
                    !isSettled -> flowOf(PaywallUiState.Loading)
                    revenueRepository.userBillingState.value != UserBillingState.AD_REQUESTED ->
                        flowOf(PaywallUiState.Finished)
                    else -> paywallState
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PaywallUiState.Loading)

    init {
        viewModelScope.launch {
            revenueRepository.refreshUnsettledPurchases()
            isPurchaseStateSettled.value = true
        }
    }

    fun loadAdIfNeeded(context: Context) {
        revenueRepository.loadAdIfNeeded(context)
    }

    fun launchPlayStoreBillingFlow(activity: Activity) {
        revenueRepository.startPlayStoreBillingUiFlow(activity)
    }

    fun showAd(activity: Activity) {
        revenueRepository.showAd(activity)
    }

    fun requestTrial() {
        revenueRepository.requestTrial()
        isTrialRequested.value = true
    }
}

private fun AdState.toAdButtonUiState(): AdButtonUiState = when (this) {
    AdState.INITIALIZED,
    AdState.LOADING -> AdButtonUiState.LOADING

    AdState.ERROR,
    AdState.READY -> AdButtonUiState.READY

    AdState.SHOWING,
    AdState.VALIDATED -> AdButtonUiState.DISABLED

    AdState.NOT_INITIALIZED -> AdButtonUiState.ERROR
}

private val AD_WATCHED_DISPLAY_DURATION = 1.seconds
