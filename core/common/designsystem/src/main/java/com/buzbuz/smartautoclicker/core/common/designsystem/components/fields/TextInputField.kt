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

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Single line text input, with the state owned by the caller.
 * Use this version when the text must be edited at the cursor position, see [TextFieldState.edit].
 *
 * @param isError true to draw the field in error.
 * @param errorText message displayed below the field when [isError] is true.
 * @param helperText message displayed below the field when there is no [errorText] displayed.
 */
@Composable
fun TextInputField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorText: String? = null,
    helperText: String? = null,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    inputTransformation: InputTransformation? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val supportingText = errorText?.takeIf { isError } ?: helperText

    OutlinedTextField(
        state = state,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(text = label) },
        trailingIcon =
            if (enabled && state.text.isNotEmpty()) { { ClearTextButton(state) } }
            else null,
        supportingText = supportingText?.let { { Text(text = it) } },
        isError = isError,
        inputTransformation = inputTransformation,
        keyboardOptions = keyboardOptions,
        lineLimits = TextFieldLineLimits.SingleLine,
        interactionSource = interactionSource,
    )
}

/**
 * Single line text input displaying [value].
 * While focused, the user input is never overwritten by [value]; the field is synchronized with it when losing focus.
 */
@Composable
fun TextInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorText: String? = null,
    helperText: String? = null,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    inputTransformation: InputTransformation? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }

    TextInputField(
        state = rememberSyncedTextFieldState(value, onValueChange, interactionSource),
        label = label,
        modifier = modifier,
        enabled = enabled,
        isError = isError,
        errorText = errorText,
        helperText = helperText,
        keyboardOptions = keyboardOptions,
        inputTransformation = inputTransformation,
        interactionSource = interactionSource,
    )
}

/**
 * Keeps a [TextFieldState] in sync with a value owned by the caller, see the value based [TextInputField].
 * Use it with the state based fields when the text selection is required, giving them the same [interactionSource].
 */
@Composable
fun rememberSyncedTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
    interactionSource: InteractionSource,
): TextFieldState {
    val state = rememberTextFieldState(value)
    val isFocused by interactionSource.collectIsFocusedAsState()
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    LaunchedEffect(value, isFocused) {
        if (!isFocused && state.text.toString() != value) state.setTextAndPlaceCursorAtEnd(value)
    }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != currentValue) currentOnValueChange(text)
        }
    }

    return state
}

@Composable
private fun ClearTextButton(state: TextFieldState) {
    IconButton(onClick = { state.clearText() }) {
        Icon(
            painter = painterResource(R.drawable.ds_ic_clear),
            contentDescription = stringResource(R.string.ds_content_desc_clear_text),
        )
    }
}

internal val DefaultKeyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)

@ComponentPreviews
@Composable
private fun TextInputFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                var name by remember { mutableStateOf("Scenario name") }
                TextInputField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Text input",
                    helperText = "Helper text",
                    inputTransformation = InputTransformation.maxLengthReject(30),
                )

                var duration by remember { mutableStateOf("") }
                TextInputField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = "Numeric input in error",
                    isError = true,
                    errorText = "Value can't be empty",
                    keyboardOptions = DefaultKeyboardOptions.copy(keyboardType = KeyboardType.Number),
                )

                TextInputField(
                    value = "Disabled",
                    onValueChange = {},
                    label = "Disabled input",
                    enabled = false,
                )
            }
        }
    }
}
