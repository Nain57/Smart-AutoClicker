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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyMessage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.ThirdPartyDirectionTexts
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getTexts
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.ThirdPartyAppState

/**
 * State of the [ThirdPartyAppContent].
 *
 * @param problem what prevents the app from being used, null if there is nothing to display.
 * @param messageGroups the messages the user can pick from, null if they can only be typed.
 * @param klickrAction the Klick'r action to set in the app, null if it doesn't need it or if the message is invalid.
 */
data class ThirdPartyAppUiState(
    val app: ThirdPartyApp,
    @param:StringRes val nameRes: Int,
    val texts: ThirdPartyDirectionTexts,
    val problem: ThirdPartyAppStatus?,
    val message: String,
    val messageError: Boolean,
    val messageGroups: List<ThirdPartyMessageGroup>?,
    val klickrAction: String?,
)

/** @param name the name of the group in the app, null for the messages without group. */
data class ThirdPartyMessageGroup(
    val name: String?,
    val messages: List<String>,
)

/** @param state the state of the app, null if it isn't known yet. */
internal fun ThirdPartyConnector.toSendingUiState(message: String?, state: ThirdPartyAppState?): ThirdPartyAppUiState =
    toUiState(
        texts = app.getTexts().sending,
        message = message.orEmpty(),
        isMessageValid = isValidForSending(message.orEmpty()),
        problem = state?.status?.takeUnless { it is ThirdPartyAppStatus.Ready },
        messageGroups = state?.messages?.toGroups(),
    )

/**
 * Receiving a Klick'r event requires nothing from the app, except being installed.
 * @param state the state of the app, null if it isn't known yet.
 */
internal fun ThirdPartyConnector.toReceptionUiState(
    message: String?,
    state: ThirdPartyAppState?,
): ThirdPartyAppUiState =
    toUiState(
        texts = app.getTexts().reception,
        message = message.orEmpty(),
        isMessageValid = isValidForReception(message.orEmpty()),
        problem = state?.status?.takeIf { it is ThirdPartyAppStatus.NotInstalled },
        messageGroups = null,
    )

private fun ThirdPartyConnector.toUiState(
    texts: ThirdPartyDirectionTexts,
    message: String,
    isMessageValid: Boolean,
    problem: ThirdPartyAppStatus?,
    messageGroups: List<ThirdPartyMessageGroup>?,
): ThirdPartyAppUiState =
    ThirdPartyAppUiState(
        app = app,
        nameRes = app.getTexts().nameRes,
        texts = texts,
        problem = problem,
        message = message,
        messageError = !isMessageValid,
        messageGroups = messageGroups,
        klickrAction =
            if (texts.actionInstructionRes != null && isMessageValid) getReceptionAction(message)
            else null,
    )

/** The messages without group are first, as the others are below the name of their group. */
private fun List<ThirdPartyMessage>.toGroups(): List<ThirdPartyMessageGroup> =
    groupBy { message -> message.group }
        .map { (group, messages) -> ThirdPartyMessageGroup(group, messages.map { it.name }) }
        .sortedBy { group -> group.name != null }
