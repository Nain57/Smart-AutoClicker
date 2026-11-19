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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/** ViewModel for the [ScreenConditionSelectionDialog]. */
@OverlayViewModel
class ScreenConditionSelectionViewModel @Inject constructor(
    destination: OverlayDestination,
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
    getScreenConditionUiItem: GetScreenConditionUiItemUseCase,
) : ViewModel() {

    private val selectionDestination: ScreenConditionSelectionDestination =
        destination as ScreenConditionSelectionDestination
    private val conditions: List<ScreenCondition> = selectionDestination.conditions

    val uiState: StateFlow<ScreenConditionSelectionUiState> = MutableStateFlow(
        ScreenConditionSelectionUiState(
            conditions = conditions.map { getScreenConditionUiItem(it) },
            isFirstDetectedSelectable = selectionDestination.onFirstDetectedSelected != null && conditions.isNotEmpty(),
        )
    ).asStateFlow()

    /** @return the selectable condition with this [id], null if there is none. */
    fun getCondition(id: Identifier): ScreenCondition? =
        conditions.find { it.id == id }

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)
}
