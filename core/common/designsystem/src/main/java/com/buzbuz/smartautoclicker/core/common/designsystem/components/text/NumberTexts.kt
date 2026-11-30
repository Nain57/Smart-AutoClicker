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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.text

import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource

import java.text.NumberFormat

/** @param plurals the resource to format, with the text of the count as only argument. */
@Composable
fun countText(@PluralsRes plurals: Int, count: Long): String =
    pluralStringResource(plurals, count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), numberText(count))

/** The [number] with the digits and the grouping of the current locale. */
@Composable
fun numberText(number: Long): String =
    NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(number)
