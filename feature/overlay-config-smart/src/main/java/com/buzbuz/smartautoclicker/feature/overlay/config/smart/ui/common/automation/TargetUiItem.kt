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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.automation

import android.graphics.drawable.Drawable

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationApp
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.AutomationDirectionTexts
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getTexts
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.AutomationAppState

/**
 * Item of the [TargetDropdownField].
 *
 * @param value the target or source of this item.
 * @param isAutomationApp true if this item belongs to the group of the automation apps.
 */
data class TargetUiItem<T>(
    val value: T,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
    val icon: TargetIcon,
    val isAutomationApp: Boolean,
)

sealed interface TargetIcon {
    data class Resource(@param:DrawableRes val iconRes: Int) : TargetIcon
    data class Application(val icon: Drawable) : TargetIcon
}

/**
 * Get the items of the targets, with only the automation apps that can be used.
 * @param keptTargets the targets always listed, even if their app isn't installed.
 */
internal fun getIntentTargetItems(
    appsState: Map<AutomationApp, AutomationAppState>,
    keptTargets: Set<IntentTarget>,
): List<TargetUiItem<IntentTarget>> =
    IntentTarget.entries
        .filter { target -> target in keptTargets || target.app.isListed(appsState) }
        .map { target ->
            val app = target.app
            when {
                app != null -> app.toItem(target, app.getTexts().sending, appsState)
                target == IntentTarget.START_APP -> TargetUiItem(
                    value = target,
                    titleRes = R.string.item_intent_target_start_app_title,
                    descriptionRes = R.string.item_intent_target_start_app_desc,
                    icon = TargetIcon.Resource(R.drawable.ic_action_send_intent),
                    isAutomationApp = false,
                )
                else -> TargetUiItem(
                    value = target,
                    titleRes = R.string.item_intent_target_raw_title,
                    descriptionRes = R.string.item_intent_target_raw_desc,
                    icon = TargetIcon.Resource(R.drawable.ic_settings_advanced),
                    isAutomationApp = false,
                )
            }
        }

/**
 * Get the items of the sources, with only the automation apps that can be used.
 * @param keptSources the sources always listed, even if their app isn't installed.
 */
internal fun getBroadcastSourceItems(
    appsState: Map<AutomationApp, AutomationAppState>,
    keptSources: Set<BroadcastSource>,
): List<TargetUiItem<BroadcastSource>> =
    BroadcastSource.entries
        .filter { source -> source in keptSources || source.app.isListed(appsState) }
        .map { source ->
            val app = source.app
            when {
                app != null -> app.toItem(source, app.getTexts().reception, appsState)
                source == BroadcastSource.SYSTEM -> TargetUiItem(
                    value = source,
                    titleRes = R.string.item_broadcast_source_system_title,
                    descriptionRes = R.string.item_broadcast_source_system_desc,
                    icon = TargetIcon.Resource(R.drawable.ic_condition_broadcast_received),
                    isAutomationApp = false,
                )
                else -> TargetUiItem(
                    value = source,
                    titleRes = R.string.item_broadcast_source_raw_title,
                    descriptionRes = R.string.item_broadcast_source_raw_desc,
                    icon = TargetIcon.Resource(R.drawable.ic_settings_advanced),
                    isAutomationApp = false,
                )
            }
        }

private fun AutomationApp?.isListed(appsState: Map<AutomationApp, AutomationAppState>): Boolean {
    if (this == null) return true
    val state = appsState[this] ?: return false
    return state.status !is AutomationAppStatus.NotInstalled
}

private fun <T> AutomationApp.toItem(
    value: T,
    texts: AutomationDirectionTexts,
    appsState: Map<AutomationApp, AutomationAppState>,
): TargetUiItem<T> =
    TargetUiItem(
        value = value,
        titleRes = getTexts().nameRes,
        descriptionRes = texts.descriptionRes,
        icon = appsState[this]?.icon?.let(TargetIcon::Application)
            ?: TargetIcon.Resource(R.drawable.ic_application_missing),
        isAutomationApp = true,
    )
