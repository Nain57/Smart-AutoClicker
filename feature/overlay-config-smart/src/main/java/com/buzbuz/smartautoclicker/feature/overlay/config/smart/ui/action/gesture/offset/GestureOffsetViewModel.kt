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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.offset

import android.graphics.Bitmap
import android.graphics.Rect

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.toDisplayString
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase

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
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
) : ViewModel() {

    private val args = destination as GestureOffsetDestination

    private val reference: GestureOffsetReference = args.condition.toReference()

    private val editedOffset: MutableStateFlow<Position.Coordinates> = MutableStateFlow(args.currentOffset)

    val uiState: StateFlow<GestureOffsetUiState> = editedOffset
        .map { offset -> offset.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), args.currentOffset.toUiState())

    fun getOffset(): Position.Coordinates =
        editedOffset.value

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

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
            reference = reference,
        )
    }
}

private fun ScreenCondition?.toReference(): GestureOffsetReference =
    when (this) {
        null -> GestureOffsetReference.Unknown
        is ScreenCondition.Image -> GestureOffsetReference.Image(condition = this, size = area.toIntSize())
        is ScreenCondition.Color -> GestureOffsetReference.Color(color = color)
        is ScreenCondition.Text -> GestureOffsetReference.Text(text = text, maxSize = detectionArea.toIntSize())
        is ScreenCondition.Number ->
            GestureOffsetReference.Text(text = SAMPLE_NUMBER, maxSize = detectionArea.toIntSize())
    }

private fun Rect.toIntSize(): IntSize =
    IntSize(width(), height())

/** The value of a number condition is unknown before its detection, a sample one represents it. */
private const val SAMPLE_NUMBER = "123"
