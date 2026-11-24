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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters

import android.content.Context

import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/** @return the last part of an action (`SCREEN_ON`), or the whole action if it only has one part. */
internal fun String.toShortActionName(): String {
    val lastDotIndex = lastIndexOf('.')

    return if (lastDotIndex != -1 && lastDotIndex != lastIndex) substring(lastDotIndex + 1)
    else this
}

/** @return the display name of a message exchanged with a third party app. */
internal fun ThirdPartyApp.getMessageDisplayName(context: Context, message: String?): String =
    context.getString(
        R.string.item_third_party_app_details,
        context.getString(getTexts().nameRes),
        message.orEmpty(),
    )

internal fun TriggerCondition.OnBroadcastReceived.getDescription(context: Context): String {
    source.app?.let { app -> return app.getMessageDisplayName(context, appMessage) }

    val systemBroadcast =
        if (source == BroadcastSource.SYSTEM) SystemBroadcast.fromAction(intentAction)
        else null
    if (systemBroadcast != null) return context.getString(systemBroadcast.nameRes)

    return context.getString(R.string.item_broadcast_received_details, intentAction.toShortActionName())
}
