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
package com.buzbuz.smartautoclicker.core.ui.composable.pro

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast

import androidx.annotation.VisibleForTesting
import androidx.core.net.toUri

import com.buzbuz.smartautoclicker.core.base.extensions.safeStartActivity
import com.buzbuz.smartautoclicker.core.ui.R

/**
 * Play Billing delivers to the account that installed the app, and the Play Store app reinstalls with that same
 * account: the listing must be opened in a web browser, never in the Play Store app.
 */
fun Context.openPlayStoreWebListing() {
    openInWebBrowser("https://play.google.com/store/apps/details?id=$packageName")
}

fun Context.openPlayStoreOrderHistory() {
    openInWebBrowser(PLAY_ORDER_HISTORY_URL)
}

/** The Play Store app claims the play.google.com links: the browser must be targeted explicitly. */
private fun Context.openInWebBrowser(url: String) {
    val browserPackage = findWebBrowserPackage()
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
        .addCategory(Intent.CATEGORY_BROWSABLE)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    if (browserPackage == null || !safeStartActivity(intent.setPackage(browserPackage))) {
        Toast.makeText(this, R.string.toast_pro_no_app, Toast.LENGTH_SHORT).show()
    }
}

@Suppress("DEPRECATION") // The flags overloads require API 33
private fun Context.findWebBrowserPackage(): String? {
    // A generic link is only claimed by the browsers, not by the apps handling a specific host.
    val probe = Intent(Intent.ACTION_VIEW, "https://".toUri()).addCategory(Intent.CATEGORY_BROWSABLE)

    return pickWebBrowserPackage(
        defaultPackage = packageManager.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName,
        candidatePackages = packageManager.queryIntentActivities(probe, 0)
            .mapNotNull { info -> info.activityInfo?.packageName },
    )
}

/**
 * @param defaultPackage the package resolved for a web link, "android" when there is no default (resolver).
 * @param candidatePackages all packages handling web links.
 * @return the package of the browser to open the link with, null if there is none.
 */
@VisibleForTesting
internal fun pickWebBrowserPackage(defaultPackage: String?, candidatePackages: List<String>): String? =
    defaultPackage?.takeIf { it.isWebBrowserCandidate() }
        ?: candidatePackages.firstOrNull { it.isWebBrowserCandidate() }

private fun String.isWebBrowserCandidate(): Boolean =
    this != PLAY_STORE_PACKAGE && this != ANDROID_RESOLVER_PACKAGE

private const val PLAY_STORE_PACKAGE = "com.android.vending"
private const val ANDROID_RESOLVER_PACKAGE = "android"
private const val PLAY_ORDER_HISTORY_URL = "https://play.google.com/store/account/orderhistory"
