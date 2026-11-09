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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toNaturalDisplayString

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** ViewModel for the [CounterSelectionDialog]. */
@OverlayViewModel
class CounterSelectionViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    editionRepository: EditionRepository,
) : ViewModel() {

    /** Null while loading. */
    val uiState: StateFlow<CounterSelectionUiState?> = editionRepository.editionState.allEditedCountersFlow
        .map { counters ->
            CounterSelectionUiState(
                counters = counters
                    .sortedBy { it.counterName }
                    .map { it.toUiItem(context) },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

private fun Counter.toUiItem(context: Context): CounterSelectionUiItem =
    CounterSelectionUiItem(
        counterName = counterName,
        counterStartingValueDesc = context.getString(
            R.string.field_counter_selection_desc,
            defaultValue.toNaturalDisplayString(maxFractionDigits = 2),
        ),
    )
