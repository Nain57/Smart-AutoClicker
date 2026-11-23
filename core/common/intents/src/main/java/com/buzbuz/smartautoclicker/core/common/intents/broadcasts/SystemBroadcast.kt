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
package com.buzbuz.smartautoclicker.core.common.intents.broadcasts

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Intent
import android.hardware.usb.UsbManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.intents.R

/**
 * The broadcasts sent by the Android system that can be received by Klick'r.
 *
 * All of them are delivered to a receiver registered at runtime, for any application and without permission. The
 * applications ones are only sent for the applications visible to Klick'r, see the queries in the manifest.
 *
 * The database migration from v27 to v28 uses its own copy of this list: changing it doesn't change the migration.
 *
 * @param action the action of the broadcast.
 * @param category the group of the broadcast.
 * @param nameRes the name of the broadcast.
 * @param dataScheme the scheme of the data URI of the broadcast, null if it has none. A filter without this scheme never
 *                   matches the broadcast.
 * @param minSdk the first Android version sending the broadcast.
 */
@SuppressLint("InlinedApi") // The actions are constants, minSdk tells if they are sent
enum class SystemBroadcast(
    val action: String,
    val category: SystemBroadcastCategory,
    @param:StringRes val nameRes: Int,
    val dataScheme: String? = null,
    val minSdk: Int = Build.VERSION_CODES.N,
) {

    SCREEN_ON(
        action = Intent.ACTION_SCREEN_ON,
        category = SystemBroadcastCategory.SCREEN,
        nameRes = R.string.system_broadcast_screen_on,
    ),
    SCREEN_OFF(
        action = Intent.ACTION_SCREEN_OFF,
        category = SystemBroadcastCategory.SCREEN,
        nameRes = R.string.system_broadcast_screen_off,
    ),
    USER_PRESENT(
        action = Intent.ACTION_USER_PRESENT,
        category = SystemBroadcastCategory.SCREEN,
        nameRes = R.string.system_broadcast_user_present,
    ),
    DREAMING_STARTED(
        action = Intent.ACTION_DREAMING_STARTED,
        category = SystemBroadcastCategory.SCREEN,
        nameRes = R.string.system_broadcast_dreaming_started,
    ),
    DREAMING_STOPPED(
        action = Intent.ACTION_DREAMING_STOPPED,
        category = SystemBroadcastCategory.SCREEN,
        nameRes = R.string.system_broadcast_dreaming_stopped,
    ),

    POWER_CONNECTED(
        action = Intent.ACTION_POWER_CONNECTED,
        category = SystemBroadcastCategory.POWER,
        nameRes = R.string.system_broadcast_power_connected,
    ),
    POWER_DISCONNECTED(
        action = Intent.ACTION_POWER_DISCONNECTED,
        category = SystemBroadcastCategory.POWER,
        nameRes = R.string.system_broadcast_power_disconnected,
    ),
    CHARGING(
        action = BatteryManager.ACTION_CHARGING,
        category = SystemBroadcastCategory.POWER,
        nameRes = R.string.system_broadcast_charging,
    ),
    DISCHARGING(
        action = BatteryManager.ACTION_DISCHARGING,
        category = SystemBroadcastCategory.POWER,
        nameRes = R.string.system_broadcast_discharging,
    ),
    BATTERY_CHANGED(
        action = Intent.ACTION_BATTERY_CHANGED,
        category = SystemBroadcastCategory.POWER,
        nameRes = R.string.system_broadcast_battery_changed,
    ),
    BATTERY_LOW(
        action = Intent.ACTION_BATTERY_LOW,
        category = SystemBroadcastCategory.POWER,
        nameRes = R.string.system_broadcast_battery_low,
    ),
    BATTERY_OKAY(
        action = Intent.ACTION_BATTERY_OKAY,
        category = SystemBroadcastCategory.POWER,
        nameRes = R.string.system_broadcast_battery_okay,
    ),
    POWER_SAVE_MODE_CHANGED(
        action = PowerManager.ACTION_POWER_SAVE_MODE_CHANGED,
        category = SystemBroadcastCategory.POWER,
        nameRes = R.string.system_broadcast_power_save_mode_changed,
    ),
    DEVICE_IDLE_MODE_CHANGED(
        action = PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED,
        category = SystemBroadcastCategory.POWER,
        nameRes = R.string.system_broadcast_device_idle_mode_changed,
    ),

    AIRPLANE_MODE_CHANGED(
        action = Intent.ACTION_AIRPLANE_MODE_CHANGED,
        category = SystemBroadcastCategory.CONNECTIVITY,
        nameRes = R.string.system_broadcast_airplane_mode_changed,
    ),
    @Suppress("DEPRECATION") // Still sent to the receivers registered at runtime
    CONNECTIVITY_CHANGED(
        action = ConnectivityManager.CONNECTIVITY_ACTION,
        category = SystemBroadcastCategory.CONNECTIVITY,
        nameRes = R.string.system_broadcast_connectivity_changed,
    ),
    WIFI_STATE_CHANGED(
        action = WifiManager.WIFI_STATE_CHANGED_ACTION,
        category = SystemBroadcastCategory.CONNECTIVITY,
        nameRes = R.string.system_broadcast_wifi_state_changed,
    ),
    WIFI_NETWORK_STATE_CHANGED(
        action = WifiManager.NETWORK_STATE_CHANGED_ACTION,
        category = SystemBroadcastCategory.CONNECTIVITY,
        nameRes = R.string.system_broadcast_wifi_network_state_changed,
    ),
    NFC_STATE_CHANGED(
        action = NfcAdapter.ACTION_ADAPTER_STATE_CHANGED,
        category = SystemBroadcastCategory.CONNECTIVITY,
        nameRes = R.string.system_broadcast_nfc_state_changed,
    ),
    DATA_SAVER_CHANGED(
        action = ConnectivityManager.ACTION_RESTRICT_BACKGROUND_CHANGED,
        category = SystemBroadcastCategory.CONNECTIVITY,
        nameRes = R.string.system_broadcast_data_saver_changed,
    ),
    LOCATION_MODE_CHANGED(
        action = LocationManager.MODE_CHANGED_ACTION,
        category = SystemBroadcastCategory.CONNECTIVITY,
        nameRes = R.string.system_broadcast_location_mode_changed,
    ),
    LOCATION_PROVIDERS_CHANGED(
        action = LocationManager.PROVIDERS_CHANGED_ACTION,
        category = SystemBroadcastCategory.CONNECTIVITY,
        nameRes = R.string.system_broadcast_location_providers_changed,
    ),

    HEADSET_PLUG(
        action = AudioManager.ACTION_HEADSET_PLUG,
        category = SystemBroadcastCategory.SOUND,
        nameRes = R.string.system_broadcast_headset_plug,
    ),
    HDMI_AUDIO_PLUG(
        action = AudioManager.ACTION_HDMI_AUDIO_PLUG,
        category = SystemBroadcastCategory.SOUND,
        nameRes = R.string.system_broadcast_hdmi_audio_plug,
    ),
    AUDIO_BECOMING_NOISY(
        action = AudioManager.ACTION_AUDIO_BECOMING_NOISY,
        category = SystemBroadcastCategory.SOUND,
        nameRes = R.string.system_broadcast_audio_becoming_noisy,
    ),
    RINGER_MODE_CHANGED(
        action = AudioManager.RINGER_MODE_CHANGED_ACTION,
        category = SystemBroadcastCategory.SOUND,
        nameRes = R.string.system_broadcast_ringer_mode_changed,
    ),
    DO_NOT_DISTURB_CHANGED(
        action = NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED,
        category = SystemBroadcastCategory.SOUND,
        nameRes = R.string.system_broadcast_do_not_disturb_changed,
    ),
    MICROPHONE_MUTE_CHANGED(
        action = AudioManager.ACTION_MICROPHONE_MUTE_CHANGED,
        category = SystemBroadcastCategory.SOUND,
        nameRes = R.string.system_broadcast_microphone_mute_changed,
        minSdk = Build.VERSION_CODES.P,
    ),

    TIME_TICK(
        action = Intent.ACTION_TIME_TICK,
        category = SystemBroadcastCategory.TIME,
        nameRes = R.string.system_broadcast_time_tick,
    ),
    TIME_CHANGED(
        action = Intent.ACTION_TIME_CHANGED,
        category = SystemBroadcastCategory.TIME,
        nameRes = R.string.system_broadcast_time_changed,
    ),
    DATE_CHANGED(
        action = Intent.ACTION_DATE_CHANGED,
        category = SystemBroadcastCategory.TIME,
        nameRes = R.string.system_broadcast_date_changed,
    ),
    TIMEZONE_CHANGED(
        action = Intent.ACTION_TIMEZONE_CHANGED,
        category = SystemBroadcastCategory.TIME,
        nameRes = R.string.system_broadcast_timezone_changed,
    ),
    NEXT_ALARM_CLOCK_CHANGED(
        action = AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED,
        category = SystemBroadcastCategory.TIME,
        nameRes = R.string.system_broadcast_next_alarm_clock_changed,
    ),

    PACKAGE_ADDED(
        action = Intent.ACTION_PACKAGE_ADDED,
        category = SystemBroadcastCategory.APPLICATIONS,
        nameRes = R.string.system_broadcast_package_added,
        dataScheme = PACKAGE_SCHEME,
    ),
    PACKAGE_REPLACED(
        action = Intent.ACTION_PACKAGE_REPLACED,
        category = SystemBroadcastCategory.APPLICATIONS,
        nameRes = R.string.system_broadcast_package_replaced,
        dataScheme = PACKAGE_SCHEME,
    ),
    PACKAGE_REMOVED(
        action = Intent.ACTION_PACKAGE_REMOVED,
        category = SystemBroadcastCategory.APPLICATIONS,
        nameRes = R.string.system_broadcast_package_removed,
        dataScheme = PACKAGE_SCHEME,
    ),
    PACKAGE_FULLY_REMOVED(
        action = Intent.ACTION_PACKAGE_FULLY_REMOVED,
        category = SystemBroadcastCategory.APPLICATIONS,
        nameRes = R.string.system_broadcast_package_fully_removed,
        dataScheme = PACKAGE_SCHEME,
    ),
    PACKAGE_CHANGED(
        action = Intent.ACTION_PACKAGE_CHANGED,
        category = SystemBroadcastCategory.APPLICATIONS,
        nameRes = R.string.system_broadcast_package_changed,
        dataScheme = PACKAGE_SCHEME,
    ),
    PACKAGE_DATA_CLEARED(
        action = Intent.ACTION_PACKAGE_DATA_CLEARED,
        category = SystemBroadcastCategory.APPLICATIONS,
        nameRes = R.string.system_broadcast_package_data_cleared,
        dataScheme = PACKAGE_SCHEME,
    ),
    PACKAGE_RESTARTED(
        action = Intent.ACTION_PACKAGE_RESTARTED,
        category = SystemBroadcastCategory.APPLICATIONS,
        nameRes = R.string.system_broadcast_package_restarted,
        dataScheme = PACKAGE_SCHEME,
    ),
    PACKAGES_SUSPENDED(
        action = Intent.ACTION_PACKAGES_SUSPENDED,
        category = SystemBroadcastCategory.APPLICATIONS,
        nameRes = R.string.system_broadcast_packages_suspended,
    ),
    PACKAGES_UNSUSPENDED(
        action = Intent.ACTION_PACKAGES_UNSUSPENDED,
        category = SystemBroadcastCategory.APPLICATIONS,
        nameRes = R.string.system_broadcast_packages_unsuspended,
    ),

    MEDIA_MOUNTED(
        action = Intent.ACTION_MEDIA_MOUNTED,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_media_mounted,
        dataScheme = ContentResolver.SCHEME_FILE,
    ),
    MEDIA_UNMOUNTED(
        action = Intent.ACTION_MEDIA_UNMOUNTED,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_media_unmounted,
        dataScheme = ContentResolver.SCHEME_FILE,
    ),
    MEDIA_EJECT(
        action = Intent.ACTION_MEDIA_EJECT,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_media_eject,
        dataScheme = ContentResolver.SCHEME_FILE,
    ),
    MEDIA_REMOVED(
        action = Intent.ACTION_MEDIA_REMOVED,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_media_removed,
        dataScheme = ContentResolver.SCHEME_FILE,
    ),
    MEDIA_BAD_REMOVAL(
        action = Intent.ACTION_MEDIA_BAD_REMOVAL,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_media_bad_removal,
        dataScheme = ContentResolver.SCHEME_FILE,
    ),
    MEDIA_CHECKING(
        action = Intent.ACTION_MEDIA_CHECKING,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_media_checking,
        dataScheme = ContentResolver.SCHEME_FILE,
    ),
    MEDIA_UNMOUNTABLE(
        action = Intent.ACTION_MEDIA_UNMOUNTABLE,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_media_unmountable,
        dataScheme = ContentResolver.SCHEME_FILE,
    ),
    MEDIA_SCANNER_STARTED(
        action = Intent.ACTION_MEDIA_SCANNER_STARTED,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_media_scanner_started,
        dataScheme = ContentResolver.SCHEME_FILE,
    ),
    MEDIA_SCANNER_FINISHED(
        action = Intent.ACTION_MEDIA_SCANNER_FINISHED,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_media_scanner_finished,
        dataScheme = ContentResolver.SCHEME_FILE,
    ),
    @Suppress("DEPRECATION") // Still sent to the receivers registered at runtime
    DEVICE_STORAGE_LOW(
        action = Intent.ACTION_DEVICE_STORAGE_LOW,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_device_storage_low,
    ),
    @Suppress("DEPRECATION") // Still sent to the receivers registered at runtime
    DEVICE_STORAGE_OK(
        action = Intent.ACTION_DEVICE_STORAGE_OK,
        category = SystemBroadcastCategory.STORAGE,
        nameRes = R.string.system_broadcast_device_storage_ok,
    ),

    CONFIGURATION_CHANGED(
        action = Intent.ACTION_CONFIGURATION_CHANGED,
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_configuration_changed,
    ),
    LOCALE_CHANGED(
        action = Intent.ACTION_LOCALE_CHANGED,
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_locale_changed,
    ),
    INPUT_METHOD_CHANGED(
        action = Intent.ACTION_INPUT_METHOD_CHANGED,
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_input_method_changed,
    ),
    CAMERA_BUTTON(
        action = Intent.ACTION_CAMERA_BUTTON,
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_camera_button,
    ),
    USB_DEVICE_ATTACHED(
        action = UsbManager.ACTION_USB_DEVICE_ATTACHED,
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_usb_device_attached,
    ),
    USB_DEVICE_DETACHED(
        action = UsbManager.ACTION_USB_DEVICE_DETACHED,
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_usb_device_detached,
    ),
    DOCK_EVENT(
        action = Intent.ACTION_DOCK_EVENT,
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_dock_event,
    ),
    // The UiModeManager actions are not compile time constants, and are null in the JVM tests
    ENTER_CAR_MODE(
        action = "android.app.action.ENTER_CAR_MODE",
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_enter_car_mode,
    ),
    EXIT_CAR_MODE(
        action = "android.app.action.EXIT_CAR_MODE",
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_exit_car_mode,
    ),
    ENTER_DESK_MODE(
        action = "android.app.action.ENTER_DESK_MODE",
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_enter_desk_mode,
    ),
    EXIT_DESK_MODE(
        action = "android.app.action.EXIT_DESK_MODE",
        category = SystemBroadcastCategory.DEVICE,
        nameRes = R.string.system_broadcast_exit_desk_mode,
    ),

    USER_FOREGROUND(
        action = Intent.ACTION_USER_FOREGROUND,
        category = SystemBroadcastCategory.USERS,
        nameRes = R.string.system_broadcast_user_foreground,
    ),
    USER_BACKGROUND(
        action = Intent.ACTION_USER_BACKGROUND,
        category = SystemBroadcastCategory.USERS,
        nameRes = R.string.system_broadcast_user_background,
    ),
    MANAGED_PROFILE_ADDED(
        action = Intent.ACTION_MANAGED_PROFILE_ADDED,
        category = SystemBroadcastCategory.USERS,
        nameRes = R.string.system_broadcast_managed_profile_added,
    ),
    MANAGED_PROFILE_REMOVED(
        action = Intent.ACTION_MANAGED_PROFILE_REMOVED,
        category = SystemBroadcastCategory.USERS,
        nameRes = R.string.system_broadcast_managed_profile_removed,
    ),
    MANAGED_PROFILE_AVAILABLE(
        action = Intent.ACTION_MANAGED_PROFILE_AVAILABLE,
        category = SystemBroadcastCategory.USERS,
        nameRes = R.string.system_broadcast_managed_profile_available,
    ),
    MANAGED_PROFILE_UNAVAILABLE(
        action = Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE,
        category = SystemBroadcastCategory.USERS,
        nameRes = R.string.system_broadcast_managed_profile_unavailable,
    ),
    MANAGED_PROFILE_UNLOCKED(
        action = Intent.ACTION_MANAGED_PROFILE_UNLOCKED,
        category = SystemBroadcastCategory.USERS,
        nameRes = R.string.system_broadcast_managed_profile_unlocked,
    );

    companion object {

        /** @return the system broadcast with this action, or null if it isn't a broadcast Klick'r can receive. */
        fun fromAction(action: String): SystemBroadcast? =
            entries.find { it.action == action }

        /** @return the system broadcasts sent by this version of Android. */
        fun getAvailable(sdk: Int = Build.VERSION.SDK_INT): List<SystemBroadcast> =
            entries.filter { it.minSdk <= sdk }
    }
}

private const val PACKAGE_SCHEME = "package"
