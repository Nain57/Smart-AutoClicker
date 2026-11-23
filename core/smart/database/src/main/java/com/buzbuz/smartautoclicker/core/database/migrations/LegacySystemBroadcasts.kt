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
package com.buzbuz.smartautoclicker.core.database.migrations

/**
 * The actions of the system broadcasts when the broadcast sources were added, in v28.
 *
 * Used by [Migration27to28] and by the deserialization of the older backups, so it must never change. This is why it
 * isn't the list displayed to the user, defined by `SystemBroadcast` in the intents module.
 */
internal val LEGACY_SYSTEM_BROADCASTS: Set<String> = setOf(
    "android.intent.action.SCREEN_ON",
    "android.intent.action.SCREEN_OFF",
    "android.intent.action.USER_PRESENT",
    "android.intent.action.DREAMING_STARTED",
    "android.intent.action.DREAMING_STOPPED",
    "android.intent.action.ACTION_POWER_CONNECTED",
    "android.intent.action.ACTION_POWER_DISCONNECTED",
    "android.os.action.CHARGING",
    "android.os.action.DISCHARGING",
    "android.intent.action.BATTERY_CHANGED",
    "android.intent.action.BATTERY_LOW",
    "android.intent.action.BATTERY_OKAY",
    "android.os.action.POWER_SAVE_MODE_CHANGED",
    "android.os.action.DEVICE_IDLE_MODE_CHANGED",
    "android.intent.action.AIRPLANE_MODE",
    "android.net.conn.CONNECTIVITY_CHANGE",
    "android.net.wifi.WIFI_STATE_CHANGED",
    "android.net.wifi.STATE_CHANGE",
    "android.nfc.action.ADAPTER_STATE_CHANGED",
    "android.net.conn.RESTRICT_BACKGROUND_CHANGED",
    "android.location.MODE_CHANGED",
    "android.location.PROVIDERS_CHANGED",
    "android.intent.action.HEADSET_PLUG",
    "android.media.action.HDMI_AUDIO_PLUG",
    "android.media.AUDIO_BECOMING_NOISY",
    "android.media.RINGER_MODE_CHANGED",
    "android.app.action.INTERRUPTION_FILTER_CHANGED",
    "android.media.action.MICROPHONE_MUTE_CHANGED",
    "android.intent.action.TIME_TICK",
    "android.intent.action.TIME_SET",
    "android.intent.action.DATE_CHANGED",
    "android.intent.action.TIMEZONE_CHANGED",
    "android.app.action.NEXT_ALARM_CLOCK_CHANGED",
    "android.intent.action.PACKAGE_ADDED",
    "android.intent.action.PACKAGE_REPLACED",
    "android.intent.action.PACKAGE_REMOVED",
    "android.intent.action.PACKAGE_FULLY_REMOVED",
    "android.intent.action.PACKAGE_CHANGED",
    "android.intent.action.PACKAGE_DATA_CLEARED",
    "android.intent.action.PACKAGE_RESTARTED",
    "android.intent.action.PACKAGES_SUSPENDED",
    "android.intent.action.PACKAGES_UNSUSPENDED",
    "android.intent.action.MEDIA_MOUNTED",
    "android.intent.action.MEDIA_UNMOUNTED",
    "android.intent.action.MEDIA_EJECT",
    "android.intent.action.MEDIA_REMOVED",
    "android.intent.action.MEDIA_BAD_REMOVAL",
    "android.intent.action.MEDIA_CHECKING",
    "android.intent.action.MEDIA_UNMOUNTABLE",
    "android.intent.action.MEDIA_SCANNER_STARTED",
    "android.intent.action.MEDIA_SCANNER_FINISHED",
    "android.intent.action.DEVICE_STORAGE_LOW",
    "android.intent.action.DEVICE_STORAGE_OK",
    "android.intent.action.CONFIGURATION_CHANGED",
    "android.intent.action.LOCALE_CHANGED",
    "android.intent.action.INPUT_METHOD_CHANGED",
    "android.intent.action.CAMERA_BUTTON",
    "android.hardware.usb.action.USB_DEVICE_ATTACHED",
    "android.hardware.usb.action.USB_DEVICE_DETACHED",
    "android.intent.action.DOCK_EVENT",
    "android.app.action.ENTER_CAR_MODE",
    "android.app.action.EXIT_CAR_MODE",
    "android.app.action.ENTER_DESK_MODE",
    "android.app.action.EXIT_DESK_MODE",
    "android.intent.action.USER_FOREGROUND",
    "android.intent.action.USER_BACKGROUND",
    "android.intent.action.MANAGED_PROFILE_ADDED",
    "android.intent.action.MANAGED_PROFILE_REMOVED",
    "android.intent.action.MANAGED_PROFILE_AVAILABLE",
    "android.intent.action.MANAGED_PROFILE_UNAVAILABLE",
    "android.intent.action.MANAGED_PROFILE_UNLOCKED",
)
