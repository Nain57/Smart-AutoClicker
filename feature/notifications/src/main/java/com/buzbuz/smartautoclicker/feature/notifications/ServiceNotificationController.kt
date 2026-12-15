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
package com.buzbuz.smartautoclicker.feature.notifications

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.os.Build
import android.util.Log

import androidx.core.app.NotificationManagerCompat

import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionPostNotification
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.base.notifications.NotificationIds
import com.buzbuz.smartautoclicker.feature.notifications.model.SERVICE_CHANNEL_ID
import com.buzbuz.smartautoclicker.feature.notifications.model.ServiceNotificationState
import com.buzbuz.smartautoclicker.feature.notifications.model.createKlickrServiceNotificationChannel
import com.buzbuz.smartautoclicker.feature.notifications.receivers.ConfigurationReceiver
import com.buzbuz.smartautoclicker.feature.notifications.receivers.NotificationActionsReceiver
import com.buzbuz.smartautoclicker.feature.notifications.ui.ServiceNotificationBuilder
import com.buzbuz.smartautoclicker.feature.notifications.ui.newServiceNotificationBuilder


class ServiceNotificationController(
    context: Context,
    private val settingsRepository: SettingsRepository,
    listener: ServiceNotificationListener,
) {

    private val notificationManager: NotificationManagerCompat =
        NotificationManagerCompat.from(context)
    private val notificationActionReceiver: NotificationActionsReceiver =
        NotificationActionsReceiver(listener::notifyAction)
    private val configurationReceiver: ConfigurationReceiver =
        ConfigurationReceiver(::updateNotification, ::onLocalesChanged)

    private var notificationState: ServiceNotificationState? = null
    private var notificationBuilder: ServiceNotificationBuilder? = null


    fun createNotification(
        context: Context,
        scenarioName: String?,
        isRunning: Boolean,
        isMenuVisible: Boolean,
        isPlayable: Boolean,
        isTutorialRunning: Boolean,
    ): Notification {
        Log.i(TAG, "Create notification")

        configurationReceiver.register(context)
        notificationActionReceiver.register(context)

        createNotificationChannel(context)

        notificationState = ServiceNotificationState(
            scenarioName = scenarioName ?: "",
            isScenarioRunning = isRunning,
            isMenuVisible = isMenuVisible,
            isPlayable = isPlayable,
            isTutorialRunning = isTutorialRunning,
            isNightMode = configurationReceiver.isNightModeEnabled,
        )

        val forceLegacyNotification = settingsRepository.isLegacyNotificationUiEnabled()

        val builder = notificationBuilder
            ?: context.newServiceNotificationBuilder(
                channelId = SERVICE_CHANNEL_ID,
                initialState = notificationState!!,
                forceLegacy = forceLegacyNotification,
            )
        notificationBuilder = builder
        return builder.build()
    }

    fun updateNotification(
        context: Context,
        isRunning: Boolean,
        isMenuVisible: Boolean,
        isPlayable: Boolean,
        isTutorialRunning: Boolean,
    ) {
        val state = notificationState ?: return

        updateNotificationState(
            context,
            state.copy(
                isScenarioRunning = isRunning,
                isMenuVisible = isMenuVisible,
                isPlayable = isPlayable,
                isTutorialRunning = isTutorialRunning,
            )
        )
    }

    private fun updateNotification(context: Context, isNightModeEnabled: Boolean) {
        val state = notificationState ?: return

        updateNotificationState(
            context,
            state.copy(isNightMode = isNightModeEnabled)
        )
    }

    private fun onLocalesChanged(context: Context) {
        val state = notificationState ?: return

        // Creating an existing channel again updates its name
        createNotificationChannel(context)
        updateNotificationState(context, state.copy(isNightMode = configurationReceiver.isNightModeEnabled))
    }

    /**
     * Change the scenario name, for a scenario switch.
     *
     * @return the updated notification, to be given to the service when the switch changes its foreground state.
     * Null if there is no notification.
     */
    fun updateScenarioName(context: Context, scenarioName: String): Notification? {
        val state = notificationState ?: return null

        updateNotificationState(context, state.copy(scenarioName = scenarioName))
        return notificationBuilder?.build()
    }

    /** The state is kept even if the notification can't be posted: a later post must not show a stale one. */
    @SuppressLint("MissingPermission")
    private fun updateNotificationState(context: Context, state: ServiceNotificationState) {
        val builder = notificationBuilder ?: return

        Log.i(TAG, "Updating notification: $state")

        notificationState = state
        builder.updateState(context, state)

        if (!PermissionPostNotification().checkIfGranted(context)) return
        notificationManager.notify(NotificationIds.FOREGROUND_SERVICE_NOTIFICATION_ID, builder.build())
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        notificationManager.createNotificationChannel(createKlickrServiceNotificationChannel(context))
    }

    fun destroyNotification() {
        configurationReceiver.unregister()
        notificationActionReceiver.unregister()
        notificationBuilder = null

        Log.i(TAG, "Notification destroyed")
    }
}

/** Tag for logs. */
private const val TAG = "ServiceNotificationManager"