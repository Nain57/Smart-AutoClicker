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

import android.util.Log
import com.android.billingclient.api.Purchase
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.cache.CachedPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.data.billing.cache.RevokedPurchase
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase
import org.json.JSONException

internal data class PurchaseDetails(
    val state: InAppPurchaseState = InAppPurchaseState.NOT_PURCHASED,
    /** True once Google Play answered the purchases query in this process. */
    val isSettled: Boolean = false,
    /** Purchase from Google Play in this process, or from the cache. */
    val purchase: ProPurchase? = null,
    val lastVerifiedMs: Long? = null,
    /** Set while the cached purchase is in its grace period. */
    val missingSinceMs: Long? = null,
    val revoked: RevokedPurchase? = null,
    /** True when the last acknowledgement attempt in this process failed. */
    val isAcknowledgeFailing: Boolean = false,
    /** True when the billing flow reported the product as owned, but its purchase was never found. */
    val isOwnedPurchaseNotFound: Boolean = false,
    /** True when the last purchases query in this process failed. */
    val isQueryFailing: Boolean = false,
)

internal fun Purchase.toProPurchase(): ProPurchase =
    ProPurchase(
        orderId = orderId?.takeIf { it.isNotEmpty() },
        purchaseTimeMs = purchaseTime.takeIf { it > 0 },
    )

internal fun CachedPurchase.toProPurchase(): ProPurchase? =
    try {
        Purchase(originalJson, signature).toProPurchase()
    } catch (ex: JSONException) {
        Log.w(TAG, "Can't parse cached purchase", ex)
        null
    }

private const val TAG = "PurchaseDetails"
