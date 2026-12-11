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
package com.buzbuz.smartautoclicker.feature.launcher.ui.settings

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.settings.pro.ProFieldUiState

/** State of the [SettingsScreen]. */
data class SettingsUiState(
    /** The switches available on this device, in display order. */
    val switches: List<Switch>,
    val showPrivacySettings: Boolean,
    /** Null when the app flavour has no billing. */
    val pro: ProFieldUiState?,
    /** The number of permissions not granted yet. */
    val missingPermissionsCount: Int,
    /** Formatted as "versionName - distribution - packageName". */
    val appVersion: String,
) {

    data class Switch(
        val type: SettingsSwitch,
        val checked: Boolean,
    )
}

enum class SettingsSection {
    PERMISSIONS,
    UI,
}

/** Declared in display order within their [section]. */
enum class SettingsSwitch(
    val section: SettingsSection,
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
) {
    FORCE_ENTIRE_SCREEN(
        SettingsSection.PERMISSIONS,
        R.string.field_force_entire_screen_title,
        R.string.field_force_entire_screen_desc,
    ),
    INPUT_BLOCK_WORKAROUND(
        SettingsSection.PERMISSIONS,
        R.string.field_input_block_workaround_title,
        R.string.field_input_block_workaround_desc,
    ),
    SCENARIO_FILTERS_UI(
        SettingsSection.UI,
        R.string.field_show_scenario_filters_ui_title,
        R.string.field_show_scenario_filters_ui_desc,
    ),
    SHOW_ON_LOCK_SCREEN(
        SettingsSection.UI,
        R.string.field_show_on_lock_screen_title,
        R.string.field_show_on_lock_screen_desc,
    ),
    LEGACY_ACTION_UI(
        SettingsSection.UI,
        R.string.field_legacy_action_ui_title,
        R.string.field_legacy_action_ui_desc,
    ),
    LEGACY_NOTIFICATION_UI(
        SettingsSection.UI,
        R.string.field_legacy_notification_ui_title,
        R.string.field_legacy_notification_ui_desc,
    ),
}
