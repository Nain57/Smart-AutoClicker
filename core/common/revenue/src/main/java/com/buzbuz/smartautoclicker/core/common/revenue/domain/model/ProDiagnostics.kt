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
package com.buzbuz.smartautoclicker.core.common.revenue.domain.model

/** Purchase information for support requests. Never contains the purchase token. */
data class ProDiagnostics(
    /** Stable, non localized name of the [ProStatus]. */
    val status: String,
    val orderId: String?,
    val purchaseTimeMs: Long?,
    val lastVerifiedMs: Long?,
    val missingSinceMs: Long?,
    val revokedAtMs: Long?,
    val lastBillingIssue: String?,
    val installerPackageName: String?,
)
