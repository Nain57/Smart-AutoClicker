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
package com.buzbuz.smartautoclicker.core.domain.model.action.intent

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp

/**
 * What an intent action interacts with.
 *
 * @param app the third party application receiving the message, null if the target isn't one.
 */
enum class IntentTarget(val app: ThirdPartyApp? = null) {
    /** Start an application selected by the user. */
    START_APP,
    /** Send a message to Tasker. */
    TASKER(ThirdPartyApp.TASKER),
    /** Send a message to MacroDroid. */
    MACRODROID(ThirdPartyApp.MACRODROID),
    /** Send the intent fully defined by the user. */
    RAW,
}
