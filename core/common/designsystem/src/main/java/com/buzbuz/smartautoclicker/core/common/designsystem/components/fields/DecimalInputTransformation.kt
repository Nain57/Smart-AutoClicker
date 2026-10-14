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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.fields

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.text.input.KeyboardType

/**
 * Rejects any user input that isn't a decimal number, and requests the decimal keyboard.
 *
 * The text being typed is accepted even if it is not a valid number yet ("", "-", "1."): the value must still be parsed
 * with [String.toDoubleOrNull] by the caller.
 *
 * @param allowNegative true to accept a leading minus sign.
 */
fun InputTransformation.Companion.decimal(allowNegative: Boolean = true): InputTransformation =
    DecimalInputTransformation(allowNegative)

private data class DecimalInputTransformation(private val allowNegative: Boolean) : InputTransformation {

    override val keyboardOptions: KeyboardOptions =
        KeyboardOptions(keyboardType = KeyboardType.Decimal)

    override fun TextFieldBuffer.transformInput() {
        if (!asCharSequence().isDecimalInput(allowNegative)) revertAllChanges()
    }
}

internal fun CharSequence.isDecimalInput(allowNegative: Boolean): Boolean =
    if (allowNegative) SIGNED_DECIMAL_INPUT_REGEX.matches(this)
    else DECIMAL_INPUT_REGEX.matches(this)

private val DECIMAL_INPUT_REGEX = Regex("""\d*\.?\d*""")
private val SIGNED_DECIMAL_INPUT_REGEX = Regex("""-?\d*\.?\d*""")
