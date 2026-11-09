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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.capture.TakeScreenshotUseCase

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import javax.inject.Inject

/** ViewModel for the [CaptureScreen]. The event edition must be started before creating it. */
@OverlayViewModel
class CaptureViewModel @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val editionRepository: EditionRepository,
    private val takeScreenshot: TakeScreenshotUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CaptureUiState>(CaptureUiState.ScreenSelection())
    val uiState: StateFlow<CaptureUiState> = _uiState.asStateFlow()

    fun captureScreen() {
        if (_uiState.value !is CaptureUiState.ScreenSelection) return
        _uiState.value = CaptureUiState.Capturing

        viewModelScope.launch {
            val screenshot = takeScreenshot()
            _uiState.value =
                if (screenshot == null) CaptureUiState.ScreenSelection(isCaptureFailed = true)
                else CaptureUiState.AreaSelection(screenshot)
        }
    }

    fun onCaptureFailureShown() {
        if ((_uiState.value as? CaptureUiState.ScreenSelection)?.isCaptureFailed != true) return
        _uiState.value = CaptureUiState.ScreenSelection()
    }

    /** Drop the screenshot to capture the screen again. */
    fun cancelAreaSelection() {
        if ((_uiState.value as? CaptureUiState.AreaSelection)?.isSaving != false) return
        _uiState.value = CaptureUiState.ScreenSelection()
    }

    /**
     * Create a new image condition with the default values from the configuration.
     *
     * @param context the Android Context, for the default condition name.
     * @param area the area of the screenshot to use as condition image, in screenshot pixels.
     */
    fun createImageCondition(context: Context, area: Rect) {
        val areaSelection = (_uiState.value as? CaptureUiState.AreaSelection)?.takeUnless { it.isSaving } ?: return
        val screenshot = areaSelection.screenshot
        _uiState.value = areaSelection.copy(isSaving = true)

        viewModelScope.launch {
            val condition = withContext(ioDispatcher) {
                val conditionBitmap = Bitmap.createBitmap(screenshot, area.left, area.top, area.width(), area.height())
                editionRepository.editedItemsBuilder.createNewImageCondition(context, area, conditionBitmap)
            }
            _uiState.value = CaptureUiState.Created(condition)
        }
    }
}
