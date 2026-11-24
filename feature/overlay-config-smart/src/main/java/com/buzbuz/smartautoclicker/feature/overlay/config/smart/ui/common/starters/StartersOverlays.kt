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
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationApp
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.ui.navigation.ActivityStarterDestination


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

/** The [RequestNotificationPermissionActivity] pops it once done. */
@MainThread
internal fun OverlayBackStack.pushNotificationPermissionRequest(context: Context) = push(
    ActivityStarterDestination(intent = RequestNotificationPermissionActivity.getStartIntent(context))
)

/** Push what allows the user to fix the status of an automation app. */
@MainThread
internal fun OverlayBackStack.pushAutomationAppFix(
    context: Context,
    app: AutomationApp,
    status: AutomationAppStatus,
) {
    val destination = when (status) {
        AutomationAppStatus.Ready -> return

        is AutomationAppStatus.NotInstalled -> ActivityStarterDestination(
            intent = getOpenWebBrowserIntent("market://details?id=${status.packageName}".toUri()),
            fallbackIntent = getOpenWebBrowserIntent(
                "https://play.google.com/store/apps/details?id=${status.packageName}".toUri()
            ),
        )

        // The RequestAutomationPermissionActivity pops it once done
        is AutomationAppStatus.MissingPermission -> ActivityStarterDestination(
            intent = RequestAutomationPermissionActivity.getStartIntent(context, app),
        )

        is AutomationAppStatus.ExternalAccessDisabled -> ActivityStarterDestination(intent = status.settingsIntent)
    }

    push(destination)
}

@MainThread
@RequiresApi(Build.VERSION_CODES.O)
internal fun OverlayBackStack.pushNotificationSettings() = push(
    ActivityStarterDestination(intent = getNotificationSettingsIntent())
)