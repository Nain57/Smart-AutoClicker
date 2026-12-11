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
package com.buzbuz.smartautoclicker.core.common.revenue.data.billing.cache

internal interface PurchaseCache {
    suspend fun get(): CachedPurchase?
    /** Saves a purchase confirmed by Google Play. Resets the missing timestamp and removes the revoked purchase. */
    suspend fun save(originalJson: String, signature: String, verifiedAtMs: Long)
    suspend fun setMissingSince(timestampMs: Long)
    /** Removes the cached purchase only, the revoked purchase is kept. */
    suspend fun clear()

    suspend fun getRevoked(): RevokedPurchase?
    /** Removes the cached purchase and keeps [revoked] in its place. */
    suspend fun revoke(revoked: RevokedPurchase)
}
