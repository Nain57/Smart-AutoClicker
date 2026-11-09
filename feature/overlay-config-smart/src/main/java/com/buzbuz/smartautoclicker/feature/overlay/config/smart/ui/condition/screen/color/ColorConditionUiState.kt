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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color

import androidx.annotation.ColorInt

/** State of the [ColorConditionDialog]. */
data class ColorConditionUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    @param:ColorInt val color: Int,
    val colorText: String,
    /** The values of the color channels, between 0 and 255. */
    val red: Int,
    val green: Int,
    val blue: Int,
    val shouldBeDetected: Boolean,
    val threshold: Int,
)

/** A channel of a RGB color, editable separately by the user. */
enum class ColorChannel { RED, GREEN, BLUE }
