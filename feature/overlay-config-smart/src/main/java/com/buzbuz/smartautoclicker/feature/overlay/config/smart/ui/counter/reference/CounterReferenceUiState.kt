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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.reference

import androidx.annotation.DrawableRes

/**
 * State of the [CounterReferenceDialog].
 *
 * @param references the actions or conditions reading or writing the counter, depending on the dialog type.
 */
data class CounterReferenceUiState(
    val references: List<CounterReferenceUiItem>,
)

/** An action or a condition referencing the counter, and the event containing it. */
data class CounterReferenceUiItem(
    @field:DrawableRes val elementIconRes: Int,
    val elementName: String,
    @field:DrawableRes val eventIconRes: Int,
    val eventName: String,
    val referenceDesc: String,
)
