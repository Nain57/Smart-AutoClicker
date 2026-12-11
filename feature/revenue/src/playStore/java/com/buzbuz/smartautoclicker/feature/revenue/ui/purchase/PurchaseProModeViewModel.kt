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
package com.buzbuz.smartautoclicker.feature.revenue.ui.purchase

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus
import com.buzbuz.smartautoclicker.feature.revenue.domain.GetProModePurchaseStateUseCase
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
internal class PurchaseProModeViewModel @Inject constructor(
    private val revenueRepository: IRevenueRepository,
    getProModePurchaseState: GetProModePurchaseStateUseCase,
) : ViewModel() {

    private val check = MutableStateFlow(PurchaseCheck(PurchaseCheckState.IDLE))

    val uiState: StateFlow<PurchaseProModeUiState> =
        combine(getProModePurchaseState(), revenueRepository.proStatus, check) { purchase, proStatus, lastCheck ->
            PurchaseProModeUiState(purchase, lastCheck.stateFor(proStatus))
        }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                PurchaseProModeUiState(ProModePurchaseState.Loading, PurchaseCheckState.IDLE),
            )

    init {
        viewModelScope.launch {
            revenueRepository.proStatus.collect { proStatus ->
                check.update { lastCheck -> lastCheck.resetFor(proStatus) }
            }
        }
    }

    fun launchPlayStoreBillingFlow(activity: Activity) {
        revenueRepository.startPlayStoreBillingUiFlow(activity)
    }

    /** Asks Google Play for the purchases again, for a purchase owned but not delivered. Ignored while checking. */
    fun checkPurchasesAgain() {
        if (check.value.state == PurchaseCheckState.CHECKING) return
        check.value = PurchaseCheck(PurchaseCheckState.CHECKING)

        viewModelScope.launch {
            val isAnswered = revenueRepository.checkPurchasesAgain()
            val proStatus = revenueRepository.proStatus.value
            check.value = PurchaseCheck(
                state = when {
                    !isAnswered -> PurchaseCheckState.PLAY_UNREACHABLE
                    proStatus is ProStatus.OwnedNotDelivered -> PurchaseCheckState.STILL_NOT_DELIVERED
                    else -> PurchaseCheckState.IDLE
                },
                proStatus = proStatus,
            )
        }
    }
}

/**
 * The last "check again" request.
 * @param proStatus the pro status when the result was received: the result doesn't apply to another status.
 */
private data class PurchaseCheck(
    val state: PurchaseCheckState,
    val proStatus: ProStatus? = null,
) {
    private fun appliesTo(currentProStatus: ProStatus): Boolean =
        state == PurchaseCheckState.CHECKING || proStatus == currentProStatus

    fun stateFor(currentProStatus: ProStatus): PurchaseCheckState =
        if (appliesTo(currentProStatus)) state else PurchaseCheckState.IDLE

    fun resetFor(currentProStatus: ProStatus): PurchaseCheck =
        if (appliesTo(currentProStatus)) this else PurchaseCheck(PurchaseCheckState.IDLE)
}
