/*
 * Copyright (C) 2023 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.common.intents

import android.net.Uri

/**
 * A constant of the Android [android.content.Intent] API, such as an action or a flag.
 *
 * @param Value the type of the constant: [String] for an action, [Int] for a flag.
 * @param value the value of the constant, as used in an intent.
 * @param displayName the name of the constant to display to the user, without its prefix.
 * @param helpUri the Android documentation of the constant.
 */
data class AndroidIntentApi<Value>(
    val value: Value,
    val displayName: String,
    val helpUri: Uri,
)
