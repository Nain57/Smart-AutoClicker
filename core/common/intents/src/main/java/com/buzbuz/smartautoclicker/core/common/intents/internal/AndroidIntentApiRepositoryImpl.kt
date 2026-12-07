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
package com.buzbuz.smartautoclicker.core.common.intents.internal

import com.buzbuz.smartautoclicker.core.common.intents.AndroidIntentApi
import com.buzbuz.smartautoclicker.core.common.intents.AndroidIntentApiRepository
import com.buzbuz.smartautoclicker.core.common.intents.internal.actions.getAndroidAPIStartActivityIntentActions
import com.buzbuz.smartautoclicker.core.common.intents.internal.actions.toAndroidIntentActions
import com.buzbuz.smartautoclicker.core.common.intents.internal.flags.getAndroidAPIBroadcastIntentFlags
import com.buzbuz.smartautoclicker.core.common.intents.internal.flags.getAndroidAPIStartActivityIntentFlags
import com.buzbuz.smartautoclicker.core.common.intents.internal.flags.toAndroidIntentFlags

import javax.inject.Inject

internal class AndroidIntentApiRepositoryImpl @Inject constructor() : AndroidIntentApiRepository {

    override fun getStartActivityIntentActions(): List<AndroidIntentApi<String>> =
        getAndroidAPIStartActivityIntentActions().toAndroidIntentActions()

    override fun getStartActivityIntentFlags(): List<AndroidIntentApi<Int>> =
        getAndroidAPIStartActivityIntentFlags().toAndroidIntentFlags()

    override fun getBroadcastIntentFlags(): List<AndroidIntentApi<Int>> =
        getAndroidAPIBroadcastIntentFlags().toAndroidIntentFlags()
}
