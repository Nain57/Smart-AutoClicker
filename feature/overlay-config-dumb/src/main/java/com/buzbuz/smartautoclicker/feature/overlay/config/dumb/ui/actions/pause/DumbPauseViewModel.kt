/*
 * Copyright (C) 2023 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.pause

import android.content.Context
import android.content.SharedPreferences

import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.findAppropriateTimeUnit
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.formatDuration
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.toDurationMs
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.getDumbConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.putPauseDurationConfig

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [DumbPauseScreen]. */
@OverlayViewModel
internal class DumbPauseViewModel @Inject constructor(
    @ApplicationContext context: Context,
    destination: OverlayDestination,
) : ViewModel() {

    private val args = destination as DumbPauseDestination

    /** Dumb config shared preferences, keeping the last saved duration as default for the next pauses. */
    private val sharedPreferences: SharedPreferences = context.getDumbConfigPreferences()

    private val editedDumbPause: MutableStateFlow<DumbAction.DumbPause> = MutableStateFlow(args.dumbPause)

    /** The unit selected by the user for the duration. It can't be deduced from the duration, 60s and 1min are equals. */
    private val durationUnit: MutableStateFlow<TimeUnitDropdownItem> =
        MutableStateFlow(args.dumbPause.pauseDurationMs.findAppropriateTimeUnit())

    val uiState: StateFlow<DumbPauseUiState> = combine(editedDumbPause, durationUnit, ::toUiState)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            toUiState(editedDumbPause.value, durationUnit.value),
        )

    fun setName(name: String) {
        editedDumbPause.update { pause -> pause.copy(name = name) }
    }

    /**
     * @param value the new duration, in the selected unit. An empty value is kept as 0 to display the field error, and
     * anything else that isn't a number is ignored.
     */
    fun setDuration(value: String) {
        val newDurationMs =
            if (value.isEmpty()) 0
            else value.toLongOrNull()?.toDurationMs(durationUnit.value) ?: return

        editedDumbPause.update { pause -> pause.copy(pauseDurationMs = newDurationMs) }
    }

    fun setTimeUnit(unit: TimeUnitDropdownItem) {
        durationUnit.value = unit
    }

    /** Notify the destination of the edited pause. Its duration is kept as default for the next ones. */
    fun saveDumbPause() {
        val pause = editedDumbPause.value
        sharedPreferences.edit { putPauseDurationConfig(pause.pauseDurationMs) }
        args.onDumbPauseSaved(pause)
    }

    fun deleteDumbPause() {
        args.onDumbPauseDeleted(editedDumbPause.value)
    }

    fun discardDumbPause() {
        args.onDumbPauseDiscarded()
    }

    private fun toUiState(pause: DumbAction.DumbPause, unit: TimeUnitDropdownItem): DumbPauseUiState {
        val isDurationValid = pause.pauseDurationMs > 0

        return DumbPauseUiState(
            canBeSaved = pause.isValid() && isDurationValid,
            name = pause.name,
            nameError = pause.name.isEmpty(),
            duration = if (isDurationValid) unit.formatDuration(pause.pauseDurationMs) else "",
            durationError = !isDurationValid,
            unit = unit,
        )
    }
}
