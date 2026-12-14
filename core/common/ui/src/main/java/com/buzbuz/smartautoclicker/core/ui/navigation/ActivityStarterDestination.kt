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
package com.buzbuz.smartautoclicker.core.ui.navigation

import android.content.Intent

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination

/**
 * Starts an Activity, and displays a menu with a back button over it until the user goes back to the previous
 * destination.
 *
 * The Activity is started once per push, when the destination is first displayed. An Activity closing itself once
 * done should also pop this destination, the menu would stay displayed otherwise.
 *
 * @param intent the Activity to start. It must have the FLAG_ACTIVITY_NEW_TASK flag, it is started from a service.
 * @param fallbackIntent started if [intent] can't be.
 */
class ActivityStarterDestination(
    val intent: Intent,
    val fallbackIntent: Intent? = null,
) : MenuDestination {
    override val menuPositionKey: String = "ActivityStarter"
}
