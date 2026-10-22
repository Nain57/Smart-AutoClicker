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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.gesture.offset

import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.position.toDisplayString

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [GestureOffsetScreen]. */
@OverlayViewModel
class GestureOffsetViewModel @Inject constructor(
    destination: OverlayDestination,
) : ViewModel() {

    private val args = destination as GestureOffsetDestination

    private val editedOffset: MutableStateFlow<Position.Coordinates> = MutableStateFlow(args.currentOffset)

    val uiState: StateFlow<GestureOffsetUiState> = editedOffset
        .map { offset -> offset.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), args.currentOffset.toUiState())

    fun getOffset(): Position.Coordinates =
        editedOffset.value

    /** Set the x offset to a literal value, 0 if it isn't a number. */
    fun setX(value: String) {
        editedOffset.update { offset -> offset.copy(x = value.toLiteral()) }
    }

    /** Set the y offset to a literal value, 0 if it isn't a number. */
    fun setY(value: String) {
        editedOffset.update { offset -> offset.copy(y = value.toLiteral()) }
    }

    /** Set the x offset to the value of the counter named [counterName]. */
    fun setXCounter(counterName: String) {
        editedOffset.update { offset -> offset.copy(x = CoordinatesValue.Counter(counterName)) }
    }

    /** Set the y offset to the value of the counter named [counterName]. */
    fun setYCounter(counterName: String) {
        editedOffset.update { offset -> offset.copy(y = CoordinatesValue.Counter(counterName)) }
    }

    /** Set both offsets to the literal values picked on the preview, replacing any counter. */
    fun setPreviewOffset(offset: IntOffset) {
        editedOffset.value = Position.Coordinates(
            x = CoordinatesValue.Literal(offset.x),
            y = CoordinatesValue.Literal(offset.y),
        )
    }

    private fun String.toLiteral(): CoordinatesValue.Literal =
        CoordinatesValue.Literal(toIntOrNull() ?: 0)

    private fun Position.Coordinates.toUiState(): GestureOffsetUiState {
        val xLiteral = x as? CoordinatesValue.Literal
        val yLiteral = y as? CoordinatesValue.Literal

        return GestureOffsetUiState(
            x = x.toDisplayString(),
            y = y.toDisplayString(),
            previewOffset =
                if (xLiteral != null && yLiteral != null) IntOffset(xLiteral.value, yLiteral.value)
                else null,
        )
    }
}
