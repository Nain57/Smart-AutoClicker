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
package com.buzbuz.smartautoclicker.core.common.revenue.data.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

import kotlin.time.Duration.Companion.days

class DebugBillingStateTests {

    @Test
    fun `forced state is settled`() {
        val details = DebugBillingState(InAppPurchaseState.PENDING, forcedAtMs = NOW_MS).applyTo(PurchaseDetails())

        assertEquals(PurchaseDetails(state = InAppPurchaseState.PENDING, isSettled = true), details)
    }

    @Test
    fun `grace period ending is 3 days before the grace end`() {
        val details = DebugPurchaseIssue.GRACE_PERIOD_ENDING.forced().applyTo(PurchaseDetails())

        assertEquals(InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED, details.state)
        assertNotNull(details.purchase)
        assertEquals(NOW_MS + 3.days.inWholeMilliseconds, details.missingSinceMs!! + MISSING_PURCHASE_GRACE_MS)
    }

    @Test
    fun `revoked keeps a tombstone`() {
        val details = DebugPurchaseIssue.REVOKED.forced().applyTo(PurchaseDetails())

        assertEquals(InAppPurchaseState.NOT_PURCHASED, details.state)
        assertEquals(NOW_MS, details.revoked?.revokedAtMs)
    }

    @Test
    fun `owned not delivered`() {
        val details = DebugPurchaseIssue.OWNED_NOT_DELIVERED.forced().applyTo(PurchaseDetails())

        assertEquals(InAppPurchaseState.NOT_PURCHASED, details.state)
        assertTrue(details.isOwnedPurchaseNotFound)
    }

    @Test
    fun `acknowledge failing`() {
        val details = DebugPurchaseIssue.ACK_FAILING.forced().applyTo(PurchaseDetails())

        assertEquals(InAppPurchaseState.PURCHASED, details.state)
        assertTrue(details.isAcknowledgeFailing)
    }

    private fun DebugPurchaseIssue.forced(): DebugBillingState =
        DebugBillingState(state, this, forcedAtMs = NOW_MS)
}

private const val NOW_MS = 1_760_000_000_000L
