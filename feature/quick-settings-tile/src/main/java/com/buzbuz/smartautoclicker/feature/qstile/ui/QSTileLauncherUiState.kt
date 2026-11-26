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
package com.buzbuz.smartautoclicker.feature.qstile.ui

/** Steps of the scenario start from the Quick Settings tile. */
internal sealed interface QSTileLauncherUiState {

    /** The service permissions must be requested before starting the scenario. */
    data object RequestPermissions : QSTileLauncherUiState

    /** The smart scenario needs the screen capture permission. */
    data class RequestMediaProjection(val forceEntireScreen: Boolean) : QSTileLauncherUiState

    /** The screen capture permission screen is displayed, waiting for its result. */
    data object WaitingMediaProjection : QSTileLauncherUiState

    /** The user refused to share the screen. */
    data object MediaProjectionDenied : QSTileLauncherUiState

    /** The device can't display the screen capture permission screen. */
    data object UnsupportedDevice : QSTileLauncherUiState

    /** The scenario is started: the other activities of the application must be closed with the launcher. */
    data object ScenarioStarted : QSTileLauncherUiState

    /** Nothing left to do, the launcher can be closed. */
    data object Finished : QSTileLauncherUiState
}
