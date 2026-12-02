/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.base.extensions

import com.google.firebase.crashlytics.CustomKeysAndValues
import com.google.firebase.crashlytics.FirebaseCrashlytics


fun Exception.throwWithKeys(keys: Map<String, String>) {
    val crashlytics = FirebaseCrashlytics.getInstance()
    keys.entries.forEach { (key, value) ->
        crashlytics.setCustomKey(key, value)
    }
    throw this
}

fun Exception.recordNonFatal() {
    FirebaseCrashlytics.getInstance().recordException(this)
}

/** Unlike setCustomKey, the keys are only attached to this event. */
fun Exception.recordNonFatal(keys: Map<String, String>) {
    val keysAndValues = CustomKeysAndValues.Builder().apply {
        keys.forEach { (key, value) -> putString(key, value) }
    }.build()
    FirebaseCrashlytics.getInstance().recordException(this, keysAndValues)
}
