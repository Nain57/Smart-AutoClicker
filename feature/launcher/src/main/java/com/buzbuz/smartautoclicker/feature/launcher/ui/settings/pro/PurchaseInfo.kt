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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings.pro

import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProDiagnostics

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Purchase information copied by the user for a support request. Not localized, as it is read by the developer, and
 * dates are in UTC so they can be matched with the Google Play console.
 */
internal fun ProDiagnostics.toPurchaseInfoText(appVersion: String): String =
    listOf(
        "Status" to status,
        "Order id" to orderId,
        "Purchase date" to purchaseTimeMs?.toUtcDate(),
        "Last verified" to lastVerifiedMs?.toUtcDate(),
        "Missing since" to missingSinceMs?.toUtcDate(),
        "Revoked at" to revokedAtMs?.toUtcDate(),
        "Last billing issue" to lastBillingIssue,
        "Installer" to installerPackageName,
        "App version" to appVersion,
    ).joinToString(separator = "\n") { (label, value) -> "$label: ${value ?: NO_VALUE}" }

private fun Long.toUtcDate(): String =
    SimpleDateFormat(UTC_DATE_PATTERN, Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(this))

private const val UTC_DATE_PATTERN = "yyyy-MM-dd HH:mm 'UTC'"
private const val NO_VALUE = "-"
