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
package com.buzbuz.smartautoclicker.core.common.intents.broadcasts

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.intents.R

/**
 * Groups of [SystemBroadcast], in display order.
 *
 * @param nameRes the name of the group.
 */
enum class SystemBroadcastCategory(@param:StringRes val nameRes: Int) {
    SCREEN(R.string.system_broadcast_category_screen),
    POWER(R.string.system_broadcast_category_power),
    CONNECTIVITY(R.string.system_broadcast_category_connectivity),
    SOUND(R.string.system_broadcast_category_sound),
    TIME(R.string.system_broadcast_category_time),
    APPLICATIONS(R.string.system_broadcast_category_applications),
    STORAGE(R.string.system_broadcast_category_storage),
    DEVICE(R.string.system_broadcast_category_device),
    USERS(R.string.system_broadcast_category_users),
}
