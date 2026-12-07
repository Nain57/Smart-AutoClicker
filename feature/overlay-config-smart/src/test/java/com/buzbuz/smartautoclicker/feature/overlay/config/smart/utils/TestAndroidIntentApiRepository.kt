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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils

import android.content.Intent
import android.net.Uri

import com.buzbuz.smartautoclicker.core.common.intents.AndroidIntentApi
import com.buzbuz.smartautoclicker.core.common.intents.AndroidIntentApiRepository

/** Provides a few actions and flags, in no particular order. [Intent.ACTION_DEFAULT] is an alias of [Intent.ACTION_VIEW]. */
internal class TestAndroidIntentApiRepository : AndroidIntentApiRepository {

    override fun getStartActivityIntentActions(): List<AndroidIntentApi<String>> = listOf(
        intentApi(Intent.ACTION_VIEW, "VIEW"),
        intentApi(Intent.ACTION_MAIN, "MAIN"),
        intentApi(Intent.ACTION_DEFAULT, "DEFAULT"),
        intentApi(Intent.ACTION_DIAL, "DIAL"),
    )

    override fun getStartActivityIntentFlags(): List<AndroidIntentApi<Int>> = listOf(
        intentApi(Intent.FLAG_ACTIVITY_NO_HISTORY, "ACTIVITY NO HISTORY"),
        intentApi(Intent.FLAG_ACTIVITY_NEW_TASK, "ACTIVITY NEW TASK"),
        intentApi(Intent.FLAG_ACTIVITY_CLEAR_TOP, "ACTIVITY CLEAR TOP"),
    )

    override fun getBroadcastIntentFlags(): List<AndroidIntentApi<Int>> = listOf(
        intentApi(Intent.FLAG_RECEIVER_NO_ABORT, "RECEIVER NO ABORT"),
        intentApi(Intent.FLAG_RECEIVER_FOREGROUND, "RECEIVER FOREGROUND"),
    )

    private fun <T> intentApi(value: T, displayName: String): AndroidIntentApi<T> =
        AndroidIntentApi(value, displayName, Uri.parse("https://test.com/$displayName"))
}
