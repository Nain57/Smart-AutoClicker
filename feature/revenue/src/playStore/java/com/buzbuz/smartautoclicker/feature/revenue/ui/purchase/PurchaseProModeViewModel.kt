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
import com.buzbuz.smartautoclicker.feature.revenue.domain.GetProModePurchaseStateUseCase
import com.buzbuz.smartautoclicker.feature.revenue.domain.ProModePurchaseState

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

@HiltViewModel
internal class PurchaseProModeViewModel @Inject constructor(
    private val revenueRepository: IRevenueRepository,
    getProModePurchaseState: GetProModePurchaseStateUseCase,
) : ViewModel() {

    val uiState: StateFlow<ProModePurchaseState> = getProModePurchaseState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProModePurchaseState.Loading)

    fun launchPlayStoreBillingFlow(activity: Activity) {
        revenueRepository.startPlayStoreBillingUiFlow(activity)
    }
}
