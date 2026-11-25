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

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.thirdparty.ThirdPartyAppTexts
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.thirdparty.ThirdPartyDirectionTexts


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
            actionStepsRes = listOf(
                R.string.third_party_tasker_reception_step_1,
                R.string.third_party_tasker_reception_step_2,
                R.string.third_party_tasker_reception_step_3,
            ),
        ),
    )

    ThirdPartyApp.MACRODROID -> ThirdPartyAppTexts(
        nameRes = R.string.third_party_macrodroid_name,
        sending = ThirdPartyDirectionTexts(
            descriptionRes = R.string.third_party_macrodroid_sending_desc,
            messageLabelRes = R.string.third_party_event_message_label,
            messageRuleRes = R.string.third_party_event_message_rule,
            actionStepsRes = listOf(
                R.string.third_party_macrodroid_sending_step_1,
                R.string.third_party_macrodroid_sending_step_2,
            ),
        ),
        reception = ThirdPartyDirectionTexts(
            descriptionRes = R.string.third_party_macrodroid_reception_desc,
            messageLabelRes = R.string.third_party_event_message_label,
            messageRuleRes = R.string.third_party_event_message_rule,
            actionStepsRes = listOf(
                R.string.third_party_macrodroid_reception_step_1,
                R.string.third_party_macrodroid_reception_step_2,
                R.string.third_party_macrodroid_reception_step_3,
            ),
        ),
    )
}
