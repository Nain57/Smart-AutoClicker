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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain

import android.content.Context

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.ui.R as UiR
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getClickPressDurationConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getEventConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getIntentTargetConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getPauseDurationConfig

internal class EditionDefaultValues {

    fun eventGroupName(context: Context): String =
        context.getString(UiR.string.default_event_group_name)
    fun eventGroupEnabledOnStart(): Boolean =
        true

    fun eventName(context: Context): String =
        context.getString(R.string.default_event_name)

    fun conditionName(context: Context): String =
        context.getString(R.string.default_condition_name)
    fun conditionThreshold(context: Context): Int =
        context.resources.getInteger(R.integer.default_condition_threshold)
    fun conditionDetectionType(): Int =
        EXACT
    fun conditionShouldBeDetected(): Boolean =
        true

    fun clickName(context: Context): String =
        context.getString(R.string.default_click_name)
    fun clickPressDuration(context: Context): Long =
        context.getEventConfigPreferences().getClickPressDurationConfig(context)

    fun gestureName(context: Context): String =
        context.getString(R.string.default_gesture_name)

    fun pauseName(context: Context): String =
        context.getString(R.string.default_pause_name)
    fun pauseDuration(context: Context): Long =
        context.getEventConfigPreferences().getPauseDurationConfig(context)

    fun intentName(context: Context): String =
        context.getString(R.string.default_intent_name)
    /** The last target used, unless it is a third party app that isn't installed any more. */
    fun intentTarget(context: Context, thirdPartyRepository: ThirdPartyRepository): IntentTarget {
        val target = context.getEventConfigPreferences().getIntentTargetConfig()
        val app = target.app ?: return target

        return if (thirdPartyRepository.getConnector(app).getInstalledPackage() != null) target
        else IntentTarget.START_APP
    }

    fun toggleEventName(context: Context): String =
        context.getString(R.string.default_toggle_event_name)
    fun eventToggleType(): ToggleEvent.ToggleType =
        ToggleEvent.ToggleType.ENABLE

    fun changeCounterName(context: Context): String =
        context.getString(R.string.default_change_counter_name)

    fun notificationName(context: Context): String =
        context.getString(R.string.default_notification_name)

    fun systemActionName(context: Context): String =
        context.getString(R.string.default_system_action_name)

    fun setTextName(context: Context): String =
        context.getString(R.string.default_set_text_name)

    fun counterComparisonOperation(): ComparisonOperation =
        ComparisonOperation.EQUALS
}