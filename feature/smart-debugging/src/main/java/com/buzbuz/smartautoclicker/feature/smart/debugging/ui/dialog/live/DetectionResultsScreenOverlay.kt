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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live

import android.graphics.Rect

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.ScreenOverlay
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.uistate.ScreenConditionResultUiState

/**
 * Draws the borders of the detected areas over the screen, green for the positive results and red for the negative
 * ones. Only usable in the content of a MenuDestination.
 *
 * @param visible false to hide the results, letting the touches reach the application below.
 */
@Composable
internal fun DetectionResultsScreenOverlay(
    results: List<ScreenConditionResultUiState>,
    visible: Boolean,
) {
    ScreenOverlay(visible = visible) {
        DetectionResultsCanvas(results = results)
    }
}

/** Positions in [results] are drawn as is: the canvas must cover the whole screen. */
@Composable
internal fun DetectionResultsCanvas(
    results: List<ScreenConditionResultUiState>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        results.forEach { result ->
            // A negative result without area has never been found on the screen
            if (!result.positive && result.coordinates.isEmpty) return@forEach

            val area = result.coordinates
            drawRect(
                color = if (result.positive) PositiveResultColor else NegativeResultColor,
                topLeft = Offset(
                    x = (area.left - RESULT_BORDERS_MARGIN_PX).toFloat(),
                    y = (area.top - RESULT_BORDERS_MARGIN_PX).toFloat(),
                ),
                size = Size(
                    width = (area.width() + RESULT_BORDERS_MARGIN_PX * 2).toFloat(),
                    height = (area.height() + RESULT_BORDERS_MARGIN_PX * 2).toFloat(),
                ),
                style = Stroke(width = RESULT_BORDERS_WIDTH_PX),
            )
        }
    }
}

private val PositiveResultColor = Color.Green
private val NegativeResultColor = Color.Red

/** The margin between the detected area and the displayed borders. */
private const val RESULT_BORDERS_MARGIN_PX = 20
private const val RESULT_BORDERS_WIDTH_PX = 10f

@ComponentPreviews
@Composable
private fun DetectionResultsCanvasPreview() {
    KlickrTheme(dynamicColor = false) {
        DetectionResultsCanvas(
            results = listOf(
                ScreenConditionResultUiState(positive = true, coordinates = Rect(50, 50, 250, 150), confidenceRate = 0.98),
                ScreenConditionResultUiState(positive = false, coordinates = Rect(80, 250, 300, 400), confidenceRate = 0.5),
            ),
        )
    }
}
