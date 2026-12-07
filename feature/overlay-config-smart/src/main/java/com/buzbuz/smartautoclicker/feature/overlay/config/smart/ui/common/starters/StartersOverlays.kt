/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.annotation.MainThread
import androidx.annotation.RequiresApi
import androidx.core.net.toUri

import com.buzbuz.smartautoclicker.core.base.data.getNotificationSettingsIntent
import com.buzbuz.smartautoclicker.core.base.data.getOpenWebBrowserIntent
import com.buzbuz.smartautoclicker.core.base.data.getOpenWebBrowserPickerIntent
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.ui.navigation.ActivityStarterDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.text.alphabet.AlphabetActivity
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.text.alphabet.AlphabetSheet


@MainThread
internal fun OverlayBackStack.pushWebBrowser(uri: Uri) = push(
    ActivityStarterDestination(
        intent = getOpenWebBrowserIntent(uri),
        fallbackIntent = getOpenWebBrowserPickerIntent(uri),
    )
)

/** The [RestartMediaProjectionActivity] pops it once done. */
@MainThread
internal fun OverlayBackStack.pushRestartMediaProjection(context: Context) = push(
    ActivityStarterDestination(intent = RestartMediaProjectionActivity.getStartIntent(context))
)

/** The [AlphabetActivity] pops it once closed. */
@MainThread
internal fun OverlayBackStack.pushAlphabetSheet(context: Context, sheet: AlphabetSheet) = push(
    ActivityStarterDestination(intent = AlphabetActivity.getStartIntent(context, sheet))
)

/** The [RequestNotificationPermissionActivity] pops it once done. */
@MainThread
internal fun OverlayBackStack.pushNotificationPermissionRequest(context: Context) = push(
    ActivityStarterDestination(intent = RequestNotificationPermissionActivity.getStartIntent(context))
)

/** Open a third party app. Does nothing if it has no activity to start. */
@MainThread
internal fun OverlayBackStack.pushThirdPartyApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    push(ActivityStarterDestination(intent = intent))
}

/** Push what allows the user to fix the status of a third party app. */
@MainThread
internal fun OverlayBackStack.pushThirdPartyAppFix(
    context: Context,
    app: ThirdPartyApp,
    status: ThirdPartyAppStatus,
) {
    val destination = when (status) {
        ThirdPartyAppStatus.Ready -> return

        is ThirdPartyAppStatus.NotInstalled -> ActivityStarterDestination(
            intent = getOpenWebBrowserIntent("market://details?id=${status.packageName}".toUri()),
            fallbackIntent = getOpenWebBrowserIntent(
                "https://play.google.com/store/apps/details?id=${status.packageName}".toUri()
            ),
        )

        // The RequestThirdPartyPermissionActivity pops it once done
        is ThirdPartyAppStatus.MissingPermission -> ActivityStarterDestination(
            intent = RequestThirdPartyPermissionActivity.getStartIntent(context, app),
        )

        is ThirdPartyAppStatus.ExternalAccessDisabled -> ActivityStarterDestination(intent = status.settingsIntent)
    }

    push(destination)
}

@MainThread
@RequiresApi(Build.VERSION_CODES.O)
internal fun OverlayBackStack.pushNotificationSettings() = push(
    ActivityStarterDestination(intent = getNotificationSettingsIntent())
)