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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.game

import android.graphics.Point

import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

import kotlin.math.roundToInt

/**
 * Space for the floating menu, locked on top of it during a tutorial game.
 *
 * @param onPositioned called with the position of the floating menu, in window coordinates.
 */
@Composable
internal fun TutorialGameMenuPlaceholder(
    isVisible: Boolean,
    onPositioned: (Point) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val offsetX = with(density) { KlickrTheme.spacing.l.roundToPx() }
    val offsetY = with(density) { KlickrTheme.spacing.m.roundToPx() }

    OutlinedCard(
        modifier = modifier
            .size(width = MENU_PLACEHOLDER_WIDTH, height = MENU_PLACEHOLDER_HEIGHT)
            .alpha(if (isVisible) 1f else 0f)
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInWindow()
                onPositioned(Point(position.x.roundToInt() + offsetX, position.y.roundToInt() + offsetY))
            },
    ) {}
}

private val MENU_PLACEHOLDER_WIDTH = 56.dp
private val MENU_PLACEHOLDER_HEIGHT = 152.dp

@ComponentPreviews
@Composable
private fun TutorialGameMenuPlaceholderPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            TutorialGameMenuPlaceholder(isVisible = true, onPositioned = {})
        }
    }
}
