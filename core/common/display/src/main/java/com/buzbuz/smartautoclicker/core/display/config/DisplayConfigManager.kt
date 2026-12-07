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
package com.buzbuz.smartautoclicker.core.display.config

import android.content.Context

import com.buzbuz.smartautoclicker.core.base.Dumpable

/**
 * Provides metrics for the screen such as orientation or display size.
 * In order for the metrics to be updated upon screen rotation, you must call [startMonitoring] first. Once the metrics
 * are no longer needed, call [stopMonitoring] to release all resources.
 */
interface DisplayConfigManager : Dumpable {

    /** The current configuration of the display. */
    val displayConfig: DisplayConfig

    /** Start the monitoring of the screen metrics. */
    fun startMonitoring(context: Context)

    /** Stop the monitoring of the screen metrics. All listeners will be unregistered. */
    fun stopMonitoring()

    /**
     * Register a new orientation listener.
     *
     * @param listener the listener to be registered.
     */
    fun addOrientationListener(listener: (Context) -> Unit)

    /** Unregister a previously registered listener. */
    fun removeOrientationListener(listener: (Context) -> Unit)
}
