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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable

import android.os.Build
import android.view.RoundedCorner

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView

/**
 * The radius of the screen corners in pixels, 0 if they are square or unknown. Used to draw along the screen borders
 * in a [ScreenOverlay].
 */
@Composable
fun rememberScreenCornerRadius(): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0f

    return LocalView.current.rootWindowInsets
        ?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)
        ?.radius
        ?.toFloat()
        ?: 0f
}
