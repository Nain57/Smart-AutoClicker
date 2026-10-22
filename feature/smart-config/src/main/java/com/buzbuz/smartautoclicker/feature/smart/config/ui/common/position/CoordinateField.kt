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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.position

import android.content.res.Configuration

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputWithButtonField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.rememberSyncedTextFieldState
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/**
 * A coordinate, with a button to use a counter value instead. The field loses the focus when the button is clicked,
 * as a focused field doesn't display the updates of [value].
 *
 * @param allowNegative true to accept a leading minus sign, for coordinates relative to another position.
 */
@Composable
internal fun CoordinateField(
    value: String,
    label: String,
    onValueChanged: (String) -> Unit,
    onCounterClicked: () -> Unit,
    modifier: Modifier = Modifier,
    allowNegative: Boolean = false,
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val inputTransformation = remember(allowNegative) {
        val maxLength = if (allowNegative) COORDINATE_MAX_LENGTH + 1 else COORDINATE_MAX_LENGTH
        CoordinateInputTransformation(allowNegative).then(InputTransformation.maxLength(maxLength))
    }

    TextInputWithButtonField(
        state = rememberSyncedTextFieldState(value, onValueChanged, interactionSource),
        label = label,
        buttonIcon = R.drawable.ic_append_counter,
        onButtonClick = {
            focusManager.clearFocus()
            onCounterClicked()
        },
        modifier = modifier,
        inputTransformation = inputTransformation,
        interactionSource = interactionSource,
    )
}

/**
 * Accepts only digits, preceded by a minus sign if [allowNegative]. A counter reference can't be edited, any input on
 * it replaces it with the typed digits, or clears it if the reference itself was modified.
 */
private class CoordinateInputTransformation(private val allowNegative: Boolean) : InputTransformation {

    override val keyboardOptions: KeyboardOptions =
        KeyboardOptions(keyboardType = KeyboardType.Number)

    override fun TextFieldBuffer.transformInput() {
        val original = originalText.toString()
        val text = asCharSequence().toString()

        val typed =
            if (!original.isCounterReference()) text
            else if (text.contains(original)) text.replaceFirst(original, "")
            else ""

        if (!typed.isValidCoordinate()) revertAllChanges()
        else if (typed != text) replace(0, length, typed)
    }

    private fun String.isValidCoordinate(): Boolean {
        val digits = if (allowNegative) removePrefix("-") else this
        return digits.all(Char::isDigit)
    }

    private fun String.isCounterReference(): Boolean =
        length > 2 && first() == '{' && last() == '}'
}

/** Enough digits for any screen size, and keeps the value in an Int. */
private const val COORDINATE_MAX_LENGTH = 5

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CoordinateFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                CoordinateField(value = "540", label = "X", onValueChanged = {}, onCounterClicked = {})
                CoordinateField(
                    value = "-25",
                    label = "Y",
                    onValueChanged = {},
                    onCounterClicked = {},
                    allowNegative = true,
                )
                CoordinateField(value = "{offset}", label = "X", onValueChanged = {}, onCounterClicked = {})
            }
        }
    }
}
