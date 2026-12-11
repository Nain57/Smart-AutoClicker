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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.then

import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits

/** Restricts a text field to at most [maxLength] digits. */
internal fun digitsWithMaxLength(maxLength: Int): InputTransformation =
    InputTransformation.digits().then(InputTransformation.maxLengthReject(maxLength))

/** @return the user input as an Int capped at [max]. Empty or invalid input is kept as 0 to display the field error. */
internal fun String.toBoundedInt(max: Int): Int =
    toIntOrNull()?.coerceAtMost(max) ?: 0

/** @return the user input as a Long capped at [max]. Empty or invalid input is kept as 0 to display the field error. */
internal fun String.toBoundedLong(max: Long): Long =
    toLongOrNull()?.coerceAtMost(max) ?: 0
