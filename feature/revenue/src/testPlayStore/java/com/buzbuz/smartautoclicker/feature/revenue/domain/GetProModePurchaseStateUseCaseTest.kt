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
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProModeInfo
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.PurchaseState

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class GetProModePurchaseStateUseCaseTest {

    private val purchaseStateFlow = MutableStateFlow(PurchaseState.NOT_PURCHASED)
    private val proModeInfoFlow = MutableStateFlow<ProModeInfo?>(null)
    private val proStatusFlow = MutableStateFlow<ProStatus>(ProStatus.BillingUnavailable(isVerifying = true))

    private lateinit var useCase: GetProModePurchaseStateUseCase

    @Before
    fun setUp() {
        val mockRevenueRepository: IRevenueRepository = mockk {
            every { purchaseState } returns purchaseStateFlow
            every { proModeInfo } returns proModeInfoFlow
            every { proStatus } returns proStatusFlow
        }
        useCase = GetProModePurchaseStateUseCase(mockRevenueRepository)
    }

    private suspend fun assertState(expected: ProModePurchaseState) =
        assertEquals(expected, useCase().first())

    @Test
    fun `loading without product info`() = runTest {
        assertState(ProModePurchaseState.Loading)
    }

    @Test
    fun `loading without price`() = runTest {
        proModeInfoFlow.value = PRO_MODE_INFO.copy(price = "")

        assertState(ProModePurchaseState.Loading)
    }

    @Test
    fun `available with the product price`() = runTest {
        proModeInfoFlow.value = PRO_MODE_INFO

        assertState(ProModePurchaseState.Available(PRO_MODE_INFO.price))
    }

    @Test
    fun `purchased, even without product info`() = runTest {
        purchaseStateFlow.value = PurchaseState.PURCHASED

        assertState(ProModePurchaseState.Purchased)
    }

    @Test
    fun `pending, even without product info`() = runTest {
        purchaseStateFlow.value = PurchaseState.PENDING

        assertState(ProModePurchaseState.Pending)
    }

    @Test
    fun `unavailable when it can't be purchased`() = runTest {
        purchaseStateFlow.value = PurchaseState.CANNOT_PURCHASE
        proModeInfoFlow.value = PRO_MODE_INFO

        assertState(ProModePurchaseState.Unavailable)
    }

    @Test
    fun `owned not delivered instead of available`() = runTest {
        proModeInfoFlow.value = PRO_MODE_INFO
        proStatusFlow.value = ProStatus.OwnedNotDelivered(isInstalledFromPlay = false)

        assertState(ProModePurchaseState.OwnedNotDelivered(isInstalledFromPlay = false))
    }

    @Test
    fun `owned not delivered, even without product info`() = runTest {
        proStatusFlow.value = ProStatus.OwnedNotDelivered(isInstalledFromPlay = true)

        assertState(ProModePurchaseState.OwnedNotDelivered(isInstalledFromPlay = true))
    }

    @Test
    fun `purchased wins over owned not delivered`() = runTest {
        purchaseStateFlow.value = PurchaseState.PURCHASED
        proStatusFlow.value = ProStatus.OwnedNotDelivered(isInstalledFromPlay = true)

        assertState(ProModePurchaseState.Purchased)
    }

    @Test
    fun `pending wins over owned not delivered`() = runTest {
        purchaseStateFlow.value = PurchaseState.PENDING
        proStatusFlow.value = ProStatus.OwnedNotDelivered(isInstalledFromPlay = true)

        assertState(ProModePurchaseState.Pending)
    }
}

private val PRO_MODE_INFO = ProModeInfo(title = "Pro", description = "Pro mode", price = "4,99 €")
