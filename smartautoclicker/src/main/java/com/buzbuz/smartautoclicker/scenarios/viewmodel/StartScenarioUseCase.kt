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
package com.buzbuz.smartautoclicker.scenarios.viewmodel

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build

import androidx.core.content.PermissionChecker

import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityService
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityServiceConnection
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario

import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Starts a scenario in the accessibility service, if the foreground service permission is granted. */
class StartScenarioUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val serviceConnection: LocalAccessibilityServiceConnection,
) {

    /** @return true if the scenario is started, false if the foreground service permission is not granted. */
    fun startDumbScenario(scenario: DumbScenario): Boolean =
        startIfPermitted { startDumbScenario(scenario) }

    /**
     * Start the overlay UI and instantiates the detection objects for a given scenario.
     *
     * This requires the media projection permission code and its data intent, they both can be retrieved using the
     * results of the activity intent provided by
     * [android.media.projection.MediaProjectionManager.createScreenCaptureIntent] (this Intent shows the dialog
     * warning about screen recording privacy). Any attempt to call this method without the correct screen capture
     * intent result will leads to a crash.
     *
     * @param resultCode the result code provided by the screen capture intent activity result callback.
     * @param data the data intent provided by the screen capture intent activity result callback.
     * @param scenario the scenario of clicks to be used for detection.
     *
     * @return true if the scenario is started, false if the foreground service permission is not granted.
     */
    fun startSmartScenario(resultCode: Int, data: Intent, scenario: Scenario): Boolean =
        startIfPermitted { startSmartScenario(resultCode, data, scenario) }

    private inline fun startIfPermitted(start: LocalAccessibilityService.() -> Unit): Boolean {
        if (!isForegroundServicePermitted()) return false

        serviceConnection.getLocalService()?.start()
        return true
    }

    private fun isForegroundServicePermitted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.P ||
                PermissionChecker.checkSelfPermission(context, Manifest.permission.FOREGROUND_SERVICE) ==
                PermissionChecker.PERMISSION_GRANTED
}
