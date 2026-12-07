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
package com.buzbuz.smartautoclicker.core.common.intents.application

import android.content.Intent

/**
 * Resolves the activities of the applications installed on the device.
 *
 * The calls query the package manager and can be slow: avoid them on the main thread.
 */
interface AndroidApplicationsRepository {

    /** @return the label of the activity started by the intent, or null if no activity can handle it. */
    fun getApplicationLabel(intent: Intent): String?

    /** @return the info of the activity started by the intent, or null if no activity can handle it. */
    fun getApplicationInfo(intent: Intent): AndroidApplicationInfo?

    /** @return the info of all activities displayed in the Android launcher. */
    fun getLauncherApplicationsInfo(): List<AndroidApplicationInfo>
}
