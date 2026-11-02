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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.brief

import android.graphics.PointF

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.brief.ClickBriefVisualization
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.brief.GestureBriefVisualization
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.brief.PauseBriefVisualization

/** The visualization of a dumb action on the screen. */
@Composable
internal fun DumbActionBriefCanvas(
    visualization: DumbActionBriefVisualization,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    when (visualization) {
        is DumbActionBriefVisualization.Click ->
            ClickBriefVisualization(visualization.position, visualization.pressDurationMs, animate, modifier)
        is DumbActionBriefVisualization.Gesture ->
            GestureBriefVisualization(visualization.description, animate, modifier)
        is DumbActionBriefVisualization.Pause ->
            PauseBriefVisualization(visualization.durationMs, animate, modifier)
    }
}

@ScreenPreviews
@Composable
private fun DumbActionBriefCanvasPreview() {
    KlickrTheme(dynamicColor = false) {
        DumbActionBriefCanvas(
            visualization = DumbActionBriefVisualization.Click(position = PointF(400f, 800f), pressDurationMs = 50),
            animate = false,
            modifier = Modifier.background(Color.DarkGray),
        )
    }
}
