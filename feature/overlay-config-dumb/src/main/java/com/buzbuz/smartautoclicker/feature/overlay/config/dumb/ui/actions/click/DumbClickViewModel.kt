/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.click

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Point

import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.actions.GESTURE_DURATION_MAX_VALUE
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MAX_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MIN_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_DELAY_MAX_MS
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.getDumbConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.putClickPressDurationConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.putClickRepeatCountConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.putClickRepeatDelayConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.toBoundedInt
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.toBoundedLong
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.toRepeatCountUiState

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [DumbClickScreen]. */
@OverlayViewModel
internal class DumbClickViewModel @Inject constructor(
    @ApplicationContext context: Context,
    destination: OverlayDestination,
) : ViewModel() {

    private val args = destination as DumbClickDestination

    /** Dumb config shared preferences, keeping the last saved values as default for the next clicks. */
    private val sharedPreferences: SharedPreferences = context.getDumbConfigPreferences()

    private val editedDumbClick: MutableStateFlow<DumbAction.DumbClick> = MutableStateFlow(args.dumbClick)

    val uiState: StateFlow<DumbClickDialogUiState> = editedDumbClick
        .map(::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), toUiState(editedDumbClick.value))

    fun setName(name: String) {
        editedDumbClick.update { click -> click.copy(name = name) }
    }

    /** @param value the user input, in milliseconds. Empty is kept as 0 to display the field error. */
    fun setPressDuration(value: String) {
        editedDumbClick.update { click ->
            click.copy(pressDurationMs = value.toBoundedLong(GESTURE_DURATION_MAX_VALUE))
        }
    }

    /** @param value the user input. Empty is kept as 0 to display the field error. */
    fun setRepeatCount(value: String) {
        editedDumbClick.update { click -> click.copy(repeatCount = value.toBoundedInt(REPEAT_COUNT_MAX_VALUE)) }
    }

    fun toggleInfiniteRepeat() {
        editedDumbClick.update { click -> click.copy(isRepeatInfinite = !click.isRepeatInfinite) }
    }

    /** @param value the user input, in milliseconds. Empty is kept as 0, the minimum delay. */
    fun setRepeatDelay(value: String) {
        editedDumbClick.update { click -> click.copy(repeatDelayMs = value.toBoundedLong(REPEAT_DELAY_MAX_MS)) }
    }

    fun setPositionX(value: String) {
        editedDumbClick.update { click ->
            click.copy(position = Point(value.toBoundedInt(Int.MAX_VALUE), click.position.y))
        }
    }

    fun setPositionY(value: String) {
        editedDumbClick.update { click ->
            click.copy(position = Point(click.position.x, value.toBoundedInt(Int.MAX_VALUE)))
        }
    }

    fun setPosition(position: Point) {
        editedDumbClick.update { click -> click.copy(position = position) }
    }

    fun getEditedDumbClick(): DumbAction.DumbClick = editedDumbClick.value

    /** Notify the destination of the edited click. Its duration and repeat values are kept as default for the next ones. */
    fun saveDumbClick() {
        val click = editedDumbClick.value.withValidInfiniteRepeat()
        sharedPreferences.edit {
            putClickPressDurationConfig(click.pressDurationMs)
            putClickRepeatCountConfig(click.repeatCount)
            putClickRepeatDelayConfig(click.repeatDelayMs)
        }
        args.onDumbClickSaved(click)
    }

    fun deleteDumbClick() {
        args.onDumbClickDeleted(editedDumbClick.value)
    }

    fun discardDumbClick() {
        args.onDumbClickDiscarded()
    }

    private fun toUiState(click: DumbAction.DumbClick): DumbClickDialogUiState =
        DumbClickDialogUiState(
            canBeSaved = click.withValidInfiniteRepeat().isValid(),
            name = click.name,
            nameError = click.name.isEmpty(),
            pressDuration = click.pressDurationMs.toString(),
            pressDurationError = click.pressDurationMs <= 0,
            repeatCount = click.toRepeatCountUiState(),
            repeatDelay = click.repeatDelayMs.toString(),
            repeatDelayError = !click.isRepeatDelayValid(),
            positionX = click.position.x.toString(),
            positionY = click.position.y.toString(),
        )
}

/** The repeat count of an infinite click isn't displayed in error: an invalid one is replaced by the minimum value. */
private fun DumbAction.DumbClick.withValidInfiniteRepeat(): DumbAction.DumbClick =
    if (isRepeatInfinite && !isRepeatCountValid()) copy(repeatCount = REPEAT_COUNT_MIN_VALUE)
    else this
