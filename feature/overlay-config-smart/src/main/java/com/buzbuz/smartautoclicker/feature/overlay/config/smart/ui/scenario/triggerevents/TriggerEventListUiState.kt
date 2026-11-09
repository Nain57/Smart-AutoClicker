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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.triggerevents

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.UiTriggerEvent

/**
 * State of the [TriggerEventListPage].
 *
 * @param events the trigger events of the scenario.
 * @param isCopyVisible true if the copy button should be displayed.
 */
data class TriggerEventListUiState(
    val events: List<UiTriggerEvent>,
    val isCopyVisible: Boolean,
)
