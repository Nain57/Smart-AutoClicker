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

import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProPurchase

/** Last purchase confirmed by Google Play, kept to survive Play services failures. */
internal data class CachedPurchase(
    val originalJson: String,
    val signature: String,
    /** First time Google Play reported the product as not owned since it was last confirmed. */
    val missingSinceMs: Long?,
    /** Last time Google Play confirmed the purchase. Null for purchases cached before it was stored. */
    val lastVerifiedMs: Long? = null,
)

/** Kept after the cached purchase was revoked, until a purchase is found again. */
internal data class RevokedPurchase(
    val purchase: ProPurchase,
    val revokedAtMs: Long,
)
