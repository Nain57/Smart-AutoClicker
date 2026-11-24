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
package com.buzbuz.smartautoclicker.core.domain.model.condition

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp

/**
 * Where the broadcast of a [TriggerCondition.OnBroadcastReceived] comes from.
 *
 * @param app the third party application sending the message, null if the source isn't one.
 */
enum class BroadcastSource(val app: ThirdPartyApp? = null) {
    /** A broadcast sent by the Android system. */
    SYSTEM,
    /** A message sent by Tasker. */
    TASKER(ThirdPartyApp.TASKER),
    /** A message sent by MacroDroid. */
    MACRODROID(ThirdPartyApp.MACRODROID),
    /** The broadcast with the action typed by the user. */
    RAW,
}
