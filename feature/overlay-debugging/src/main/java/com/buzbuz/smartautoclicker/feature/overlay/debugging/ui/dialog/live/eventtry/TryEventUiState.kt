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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.eventtry

import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.uistate.EventResultUiState

/**
 * @param result the last processing result of the tried event, null if there is none to display.
 * @param isOverlayVisible false when the results are hidden from the screen to let the touches reach the application
 *                         below.
 */
data class TryEventUiState(
    val result: EventResultUiState? = null,
    val isOverlayVisible: Boolean = true,
)
