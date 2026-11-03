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
package com.buzbuz.smartautoclicker.feature.revenue.domain

import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.PurchaseState

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

import javax.inject.Inject

/** Combines the purchase state and the pro mode product information into the state of the purchase. */
internal class GetProModePurchaseStateUseCase @Inject constructor(
    private val revenueRepository: IRevenueRepository,
) {

    operator fun invoke(): Flow<ProModePurchaseState> =
        combine(revenueRepository.purchaseState, revenueRepository.proModeInfo) { purchaseState, info ->
            val price = info?.price
            when {
                purchaseState == PurchaseState.PURCHASED -> ProModePurchaseState.Purchased
                purchaseState == PurchaseState.PENDING -> ProModePurchaseState.Pending
                purchaseState == PurchaseState.CANNOT_PURCHASE -> ProModePurchaseState.Unavailable
                price.isNullOrEmpty() -> ProModePurchaseState.Loading
                else -> ProModePurchaseState.Available(price)
            }
        }
}

internal sealed interface ProModePurchaseState {

    /** Google Play hasn't provided the product information yet. */
    data object Loading : ProModePurchaseState

    /** The pro mode can be bought for [price]. */
    data class Available(val price: String) : ProModePurchaseState

    /** The purchase is waiting for the payment validation. */
    data object Pending : ProModePurchaseState

    /** The pro mode can't be bought on this device. */
    data object Unavailable : ProModePurchaseState

    /** The user already owns the pro mode. */
    data object Purchased : ProModePurchaseState
}
