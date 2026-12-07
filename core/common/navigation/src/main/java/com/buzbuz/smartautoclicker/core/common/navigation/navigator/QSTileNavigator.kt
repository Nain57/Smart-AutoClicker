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
package com.buzbuz.smartautoclicker.core.common.navigation.navigator

import android.content.Context
import android.content.Intent
import com.buzbuz.smartautoclicker.core.common.navigation.NavigationEntryPoint
import dagger.hilt.EntryPoints

interface QSTileNavigator {

    /** The intent starting the scenario bound to the Quick Settings tile [slot]. */
    fun getLauncherIntent(context: Context, slot: Int): Intent
}

fun Context.getQSTileNavigator(): QSTileNavigator =
    EntryPoints
        .get(applicationContext, NavigationEntryPoint::class.java)
        .qsTileNavigator()
