/*
 * Copyright (C) 2025 Kevin Buzeau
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

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log

import com.buzbuz.smartautoclicker.core.base.SafeBroadcastReceiver
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.cache.RevokedPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase

import kotlin.time.Duration.Companion.days

/**
 * Use to simulate the purchase state while in debug.
 *
 * The following command will change the purchase state:
 * adb shell "am broadcast \
 *     -a com.buzbuz.smartautoclicker.feature.revenue.data.billing.TEST_STATE \
 *     --es EXTRA_STATE PurchaseState"
 *
 * With PurchaseState being the enum value name of the wanted [InAppPurchaseState], the name of a
 * [DebugPurchaseIssue], or nothing to stop forcing the state.
 */
internal class DebugBillingStateReceiver(
    private val onNewState: (DebugBillingState?) -> Unit,
) : SafeBroadcastReceiver(IntentFilter(BROADCAST_ACTION)) {

    override fun onReceive(context: Context?, intent: Intent?) {
        intent ?: return
        intent.getStringExtra(EXTRA_STATE).toDebugBillingState().let(onNewState)
    }

    private fun String?.toDebugBillingState(): DebugBillingState? {
        val billingState = when (this) {
            null -> null
            in InAppPurchaseState.entries.map { it.name } ->
                DebugBillingState(InAppPurchaseState.valueOf(this))
            in DebugPurchaseIssue.entries.map { it.name } ->
                DebugPurchaseIssue.valueOf(this).let { issue -> DebugBillingState(issue.state, issue) }
            else -> {
                Log.e(TAG, "Invalid billing state")
                null
            }
        }

        Log.d(TAG, "Forcing $billingState")

        return billingState
    }
}

/**
 * Purchase issues that can't be reproduced with Google Play test accounts.
 * @param state the purchase state reported with this issue.
 */
internal enum class DebugPurchaseIssue(val state: InAppPurchaseState) {
    /** Missing purchase, at the start of its grace period. */
    GRACE_PERIOD(InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED),
    /** Missing purchase, 3 days before the end of its grace period. */
    GRACE_PERIOD_ENDING(InAppPurchaseState.PURCHASED_AND_ACKNOWLEDGED),
    /** Purchase revoked after its grace period. */
    REVOKED(InAppPurchaseState.NOT_PURCHASED),
    /** Google Play says the product is owned, but never returns its purchase. */
    OWNED_NOT_DELIVERED(InAppPurchaseState.NOT_PURCHASED),
    /** The purchase acknowledgement failed. */
    ACK_FAILING(InAppPurchaseState.PURCHASED),
}

/** @param forcedAtMs the time when the state was forced, the issue dates are relative to it. */
internal data class DebugBillingState(
    val state: InAppPurchaseState,
    val issue: DebugPurchaseIssue? = null,
    val forcedAtMs: Long = System.currentTimeMillis(),
)

internal fun DebugBillingState.applyTo(details: PurchaseDetails): PurchaseDetails {
    val forced = details.copy(state = state, isSettled = true)
    val purchase = forced.purchase ?: DEBUG_PURCHASE

    return when (issue) {
        null -> forced
        DebugPurchaseIssue.GRACE_PERIOD -> forced.copy(
            purchase = purchase,
            missingSinceMs = forcedAtMs - 1.days.inWholeMilliseconds,
        )
        DebugPurchaseIssue.GRACE_PERIOD_ENDING -> forced.copy(
            purchase = purchase,
            missingSinceMs = forcedAtMs - MISSING_PURCHASE_GRACE_MS + 3.days.inWholeMilliseconds,
        )
        DebugPurchaseIssue.REVOKED -> forced.copy(revoked = RevokedPurchase(purchase, revokedAtMs = forcedAtMs))
        DebugPurchaseIssue.OWNED_NOT_DELIVERED -> forced.copy(isOwnedPurchaseNotFound = true)
        DebugPurchaseIssue.ACK_FAILING -> forced.copy(purchase = purchase, isAcknowledgeFailing = true)
    }
}

private val DEBUG_PURCHASE = ProPurchase(orderId = "GPA.0000-DEBUG", purchaseTimeMs = 1_700_000_000_000)

private const val BROADCAST_ACTION = "com.buzbuz.smartautoclicker.feature.revenue.data.billing.TEST_STATE"
private const val EXTRA_STATE = "EXTRA_STATE"

private const val TAG = "DebugBillingStateReceiver"
