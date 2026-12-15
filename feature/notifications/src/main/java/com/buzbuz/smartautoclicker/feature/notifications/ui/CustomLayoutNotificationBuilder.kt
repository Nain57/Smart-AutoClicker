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
package com.buzbuz.smartautoclicker.feature.notifications.ui

import android.app.Notification
import android.content.Context
import android.content.res.Configuration
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.graphics.ColorUtils
import com.buzbuz.smartautoclicker.feature.notifications.R
import com.buzbuz.smartautoclicker.core.ui.utils.notificationIconResId
import com.buzbuz.smartautoclicker.feature.notifications.model.ServiceNotificationAction
import com.buzbuz.smartautoclicker.feature.notifications.model.ServiceNotificationState
import com.buzbuz.smartautoclicker.feature.notifications.model.getPendingIntent

internal class CustomLayoutNotificationBuilder(
    context: Context,
    channelId: String,
    initialState: ServiceNotificationState,
) : ServiceNotificationBuilder(context, channelId) {

    private lateinit var customContentView: RemoteViews
    private lateinit var customBigContentView: RemoteViews

    init {
        setSmallIcon(notificationIconResId())
        setCategory(Notification.CATEGORY_SERVICE)
        setOngoing(true)
        setLocalOnly(true)
        setStyle(NotificationCompat.DecoratedCustomViewStyle())

        updateState(context, initialState)
    }

    /**
     * Inflate the custom views in our own process.
     *
     * The system UI inflates them in its own process once the notification is posted, and any failure
     * there is reported back as an asynchronous RemoteServiceException that kills the app. Inflating
     * here first lets [newServiceNotificationBuilder] fall back to the legacy notification instead.
     */
    fun checkCustomViewsInflation(context: Context) {
        val parent = FrameLayout(context)
        customContentView.apply(context, parent)
        customBigContentView.apply(context, parent)
    }

    override fun updateState(context: Context, state: ServiceNotificationState) {
        val themedContext = context.withNightMode(state.isNightMode)
        customContentView = getCustomContentView(themedContext, state)
        customBigContentView = getCustomBigContentView(themedContext, state)
        setCustomContentView(customContentView)
        setCustomBigContentView(customBigContentView)
    }

    private fun getCustomContentView(context: Context, state: ServiceNotificationState): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_service).apply {
            setTextViewText(R.id.text_scenario_name, state.scenarioName)
            setTextViewText(
                R.id.text_status,
                context.getString(
                    R.string.notification_subtitle,
                    context.getString(R.string.notification_service_channel_name),
                    context.getString(state.statusTextRes()),
                ),
            )
            setTextColor(R.id.text_status, context.getColor(state.statusTextColorRes()))

            addPlayPauseAction(context, state)
            addIconAction(context, R.id.button_show_hide, state.showHideAction())
            setInt(
                R.id.button_show_hide,
                "setBackgroundResource",
                if (state.isMenuVisible) R.drawable.background_icon_borderless else R.drawable.background_icon_tonal,
            )
            setIconButtonEnabled(R.id.button_show_hide, state.isShowHideEnabled)
            addIconAction(context, R.id.button_scenarios, ServiceNotificationAction.Scenarios)
            setIconButtonEnabled(R.id.button_scenarios, state.isScenariosEnabled)
            addIconAction(context, R.id.button_stop, ServiceNotificationAction.Stop)
        }

    private fun getCustomBigContentView(context: Context, state: ServiceNotificationState): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_service_big).apply {
            setTextViewText(R.id.text_scenario_name, state.scenarioName)
            setTextViewCompoundDrawablesRelative(
                R.id.text_status,
                if (state.isScenarioRunning) R.drawable.ic_notification_status_dot_running
                else R.drawable.ic_notification_status_dot_stopped,
                0, 0, 0,
            )
            setTextViewText(R.id.text_status, context.getString(state.statusTextRes()))
            setTextColor(R.id.text_status, context.getColor(state.statusTextColorRes()))

            addPlayPauseAction(context, state)

            val showHideAction = state.showHideAction()
            setImageViewResource(R.id.image_show_hide, showHideAction.iconRes)
            setTextViewText(R.id.text_show_hide, context.getString(showHideAction.textRes))
            addClickAction(context, R.id.button_show_hide, showHideAction)
            setPillButtonEnabled(
                context,
                R.id.button_show_hide,
                R.id.image_show_hide,
                R.id.text_show_hide,
                state.isShowHideEnabled,
            )

            addClickAction(context, R.id.button_scenarios, ServiceNotificationAction.Scenarios)
            setPillButtonEnabled(
                context,
                R.id.button_scenarios,
                R.id.image_scenarios,
                R.id.text_scenarios,
                state.isScenariosEnabled,
            )
            addClickAction(context, R.id.button_stop, ServiceNotificationAction.Stop)
        }

    private fun RemoteViews.addPlayPauseAction(context: Context, state: ServiceNotificationState) {
        addIconAction(context, R.id.button_play_pause, state.playPauseAction())
        setIconButtonEnabled(R.id.button_play_pause, state.isPlayPauseEnabled)
    }

    private fun RemoteViews.setIconButtonEnabled(@IdRes viewId: Int, isEnabled: Boolean) {
        setBoolean(viewId, "setEnabled", isEnabled)
        // View.setAlpha can't be used by RemoteViews before Android 12, the background reacts to the enabled state
        setInt(viewId, "setImageAlpha", isEnabled.toImageAlpha())
    }

    /** The pill is a layout: its children are dimmed one by one, View.setAlpha being unavailable before Android 12. */
    private fun RemoteViews.setPillButtonEnabled(
        context: Context,
        @IdRes viewId: Int,
        @IdRes imageId: Int,
        @IdRes textId: Int,
        isEnabled: Boolean,
    ) {
        setBoolean(viewId, "setEnabled", isEnabled)
        setInt(imageId, "setImageAlpha", isEnabled.toImageAlpha())
        val textColor = context.getColor(R.color.notification_tonal_content)
        setTextColor(
            textId,
            if (isEnabled) textColor else ColorUtils.setAlphaComponent(textColor, DISABLED_IMAGE_ALPHA),
        )
    }

    private fun RemoteViews.addIconAction(context: Context, @IdRes viewId: Int, action: ServiceNotificationAction) {
        setImageViewResource(viewId, action.iconRes)
        addClickAction(context, viewId, action)
    }

    private fun RemoteViews.addClickAction(context: Context, @IdRes viewId: Int, action: ServiceNotificationAction) {
        setContentDescription(viewId, context.getString(action.contentDescRes))
        setOnClickPendingIntent(viewId, action.getPendingIntent(context))
    }
}

private const val ENABLED_IMAGE_ALPHA = 255
/** Material disabled content opacity: 38%. */
private const val DISABLED_IMAGE_ALPHA = 97

private fun Boolean.toImageAlpha(): Int =
    if (this) ENABLED_IMAGE_ALPHA else DISABLED_IMAGE_ALPHA

private fun ServiceNotificationState.playPauseAction(): ServiceNotificationAction =
    if (isScenarioRunning) ServiceNotificationAction.Pause else ServiceNotificationAction.Play

private fun ServiceNotificationState.showHideAction(): ServiceNotificationAction =
    if (isMenuVisible) ServiceNotificationAction.Hide else ServiceNotificationAction.Show

@StringRes
private fun ServiceNotificationState.statusTextRes(): Int =
    if (isScenarioRunning) R.string.notification_status_running else R.string.notification_status_stopped

@ColorRes
private fun ServiceNotificationState.statusTextColorRes(): Int =
    if (isScenarioRunning) R.color.notification_accent else R.color.notification_text_secondary

/**
 * The colours set from code are resolved in our process, while the layout ones are resolved by the system UI.
 * Use the night mode the notification is built for, so both always agree.
 */
private fun Context.withNightMode(isNightMode: Boolean): Context {
    val nightFlag = if (isNightMode) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
    if (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == nightFlag) return this

    val config = Configuration(resources.configuration).apply {
        uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightFlag
    }
    return createConfigurationContext(config)
}
