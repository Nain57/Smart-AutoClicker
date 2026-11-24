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

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * The texts of a third party app.
 *
 * @param nameRes the name of the app. It can't be read from the device when the app isn't installed.
 * @param sending the texts displayed to send a message to the app.
 * @param reception the texts displayed to receive a message from the app.
 */
data class ThirdPartyAppTexts(
    @param:StringRes val nameRes: Int,
    val sending: ThirdPartyDirectionTexts,
    val reception: ThirdPartyDirectionTexts,
)

/**
 * @param descriptionRes what is done with the app.
 * @param messageLabelRes the name of the message for the app.
 * @param messageRuleRes the rule to follow for the message to be valid.
 * @param actionInstructionRes where to set the Klick'r action in the app, as HTML. Null if the app doesn't need it.
 * @param extrasDescriptionRes what the extras become in the app, null if they are received as they are.
 */
data class ThirdPartyDirectionTexts(
    @param:StringRes val descriptionRes: Int,
    @param:StringRes val messageLabelRes: Int,
    @param:StringRes val messageRuleRes: Int,
    @param:StringRes val actionInstructionRes: Int? = null,
    @param:StringRes val extrasDescriptionRes: Int? = null,
)

/** The only place depending on a given third party app: everything else must get what it displays from here. */
internal fun ThirdPartyApp.getTexts(): ThirdPartyAppTexts = when (this) {
    ThirdPartyApp.TASKER -> ThirdPartyAppTexts(
        nameRes = R.string.third_party_tasker_name,
        sending = ThirdPartyDirectionTexts(
            descriptionRes = R.string.third_party_tasker_sending_desc,
            messageLabelRes = R.string.third_party_tasker_sending_message_label,
            messageRuleRes = R.string.third_party_tasker_sending_message_rule,
            extrasDescriptionRes = R.string.third_party_tasker_sending_extras_desc,
        ),
        reception = ThirdPartyDirectionTexts(
            descriptionRes = R.string.third_party_tasker_reception_desc,
            messageLabelRes = R.string.third_party_event_message_label,
            messageRuleRes = R.string.third_party_event_message_rule,
            actionInstructionRes = R.string.third_party_tasker_reception_action_instruction,
        ),
    )

    ThirdPartyApp.MACRODROID -> ThirdPartyAppTexts(
        nameRes = R.string.third_party_macrodroid_name,
        sending = ThirdPartyDirectionTexts(
            descriptionRes = R.string.third_party_macrodroid_sending_desc,
            messageLabelRes = R.string.third_party_event_message_label,
            messageRuleRes = R.string.third_party_event_message_rule,
            actionInstructionRes = R.string.third_party_macrodroid_sending_action_instruction,
        ),
        reception = ThirdPartyDirectionTexts(
            descriptionRes = R.string.third_party_macrodroid_reception_desc,
            messageLabelRes = R.string.third_party_event_message_label,
            messageRuleRes = R.string.third_party_event_message_rule,
            actionInstructionRes = R.string.third_party_macrodroid_reception_action_instruction,
        ),
    )
}
