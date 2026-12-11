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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model

import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class ProGraceReminderTest {

    @Test
    fun `no reminder outside of the grace period`() {
        listOf(
            ProStatus.Verified(purchase = PURCHASE),
            ProStatus.Cached(purchase = PURCHASE, lastVerifiedMs = null),
            ProStatus.Revoked(purchase = PURCHASE, revokedAtMs = NOW_MS, price = null, isInstalledFromPlay = true),
            ProStatus.OwnedNotDelivered(isInstalledFromPlay = true),
            ProStatus.NotPurchased(price = "4,99 €"),
            ProStatus.NotAvailable,
        ).forEach { status ->
            assertNull("$status", status.toGraceReminder(dismissedAtMs = 0, nowMs = NOW_MS))
        }
    }

    @Test
    fun `no reminder before the last 7 days`() {
        val status = gracePeriod(graceEndMs = NOW_MS + 7.days.inWholeMilliseconds + 1)

        assertNull(status.toGraceReminder(dismissedAtMs = 0, nowMs = NOW_MS))
    }

    @Test
    fun `reminder from the start of the last 7 days`() {
        val graceEndMs = NOW_MS + 7.days.inWholeMilliseconds

        assertEquals(
            ProGraceReminderUiState(graceEndMs),
            gracePeriod(graceEndMs).toGraceReminder(dismissedAtMs = 0, nowMs = NOW_MS),
        )
    }

    @Test
    fun `reminder hidden for a day once dismissed`() {
        val status = gracePeriod(graceEndMs = NOW_MS + 3.days.inWholeMilliseconds)

        assertNull(status.toGraceReminder(dismissedAtMs = NOW_MS, nowMs = NOW_MS))
        assertNull(status.toGraceReminder(dismissedAtMs = NOW_MS - 23.hours.inWholeMilliseconds, nowMs = NOW_MS))
    }

    @Test
    fun `reminder back a day after its dismissal`() {
        val graceEndMs = NOW_MS + 3.days.inWholeMilliseconds

        assertEquals(
            ProGraceReminderUiState(graceEndMs),
            gracePeriod(graceEndMs).toGraceReminder(
                dismissedAtMs = NOW_MS - 1.days.inWholeMilliseconds,
                nowMs = NOW_MS,
            ),
        )
    }

    @Test
    fun `reminder displayed if dismissed in the future, after a clock change`() {
        val graceEndMs = NOW_MS + 3.days.inWholeMilliseconds

        assertEquals(
            ProGraceReminderUiState(graceEndMs),
            gracePeriod(graceEndMs).toGraceReminder(
                dismissedAtMs = NOW_MS + 1.hours.inWholeMilliseconds,
                nowMs = NOW_MS,
            ),
        )
    }

    private fun gracePeriod(graceEndMs: Long): ProStatus.GracePeriod =
        ProStatus.GracePeriod(
            purchase = PURCHASE,
            lastVerifiedMs = null,
            missingSinceMs = graceEndMs - 30.days.inWholeMilliseconds,
            graceEndMs = graceEndMs,
            isInstalledFromPlay = true,
        )
}

private const val NOW_MS = 1_760_000_000_000L
private val PURCHASE = ProPurchase(orderId = "GPA.1234", purchaseTimeMs = 1_750_000_000_000)
