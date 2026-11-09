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

import androidx.compose.ui.unit.IntOffset

/**
 * @param x the x offset as displayed in its field: the number, or the counter reference as `{name}`.
 * @param y the y offset as displayed in its field: the number, or the counter reference as `{name}`.
 * @param previewOffset the offset in px drawn over the preview, null if any of its coordinates is a counter.
 */
data class GestureOffsetUiState(
    val x: String,
    val y: String,
    val previewOffset: IntOffset?,
)
