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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.prototype

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel

import kotlinx.coroutines.flow.StateFlow

import javax.inject.Inject

/**
 * Evaluates the ViewModels of the overlay entries: injected by Hilt with a singleton, the destination of its entry and
 * a SavedStateHandle.
 *
 * A new instance is created for each dialog entry, kept while the dialog is hidden below another one, and cleared once
 * popped: the click count is kept until then.
 */
@OverlayViewModel
internal class PrototypeDialogViewModel @Inject constructor(
    destination: OverlayDestination,
    private val savedStateHandle: SavedStateHandle,
    session: PrototypeSession,
) : ViewModel() {

    val depth: Int = (destination as PrototypeDialogDestination).depth

    /** Unique for each created ViewModel, to check they are not created again during the entry lifetime. */
    val instanceNumber: Int = ++session.dialogViewModelCount

    val clickCount: StateFlow<Int> = savedStateHandle.getStateFlow(KEY_CLICK_COUNT, 0)

    fun onCounterClicked() {
        savedStateHandle[KEY_CLICK_COUNT] = clickCount.value + 1
    }
}

private const val KEY_CLICK_COUNT = "clickCount"
