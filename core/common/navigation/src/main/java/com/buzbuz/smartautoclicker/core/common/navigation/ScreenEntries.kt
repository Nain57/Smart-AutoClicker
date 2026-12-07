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
package com.buzbuz.smartautoclicker.core.common.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder

/**
 * The Compose screens declared by a module, hosted in the NavHost of another module.
 *
 * Contributed to the host with a Hilt multibinding, once per module:
 * ```
 * @Binds @IntoSet
 * abstract fun bindsMyScreenEntries(entries: MyScreenEntries): ScreenEntries
 * ```
 * Other modules navigate to the module's entry screens through the public routes declared in
 * core:common:navigation, such as [BackupRoute]. Every other destination and route stays internal to its module.
 */
interface ScreenEntries {

    /** Add the destinations of the module to the graph, navigating between them with [navController]. */
    fun NavGraphBuilder.register(navController: NavController)
}
