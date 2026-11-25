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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.CheckableIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * [TextInputField] with an icon button at its end, with the state owned by the caller.
 *
 * @param buttonChecked null for a simple action button. Otherwise, the button is a toggle and the input is
 * disabled while it is checked.
 * @param showButton false to hide the button.
 * @param buttonEnabled false to grey out the button. The input isn't affected.
 */
@Composable
fun TextInputWithButtonField(
    state: TextFieldState,
    label: String,
    @DrawableRes buttonIcon: Int,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonContentDescription: String? = null,
    buttonChecked: Boolean? = null,
    showButton: Boolean = true,
    buttonEnabled: Boolean = true,
    isError: Boolean = false,
    errorText: String? = null,
    helperText: String? = null,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    inputTransformation: InputTransformation? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
    ) {
        TextInputField(
            state = state,
            label = label,
            modifier = Modifier.weight(1f),
            enabled = buttonChecked != true,
            isError = isError,
            errorText = errorText,
            helperText = helperText,
            keyboardOptions = keyboardOptions,
            inputTransformation = inputTransformation,
            interactionSource = interactionSource,
        )

        if (showButton) {
            // Centers the button on the text box, ignoring the label space above it and the error text below.
            Box(
                modifier = Modifier
                    .padding(top = KlickrTheme.spacing.s)
                    .height(OutlinedTextFieldDefaults.MinHeight),
                contentAlignment = Alignment.Center,
            ) {
                InputButton(buttonIcon, buttonContentDescription, buttonChecked, buttonEnabled, onButtonClick)
            }
        }
    }
}

/**
 * [TextInputField] with an icon button at its end, displaying [value].
 * While focused, the user input is never overwritten by [value]; the field is synchronized with it when losing focus.
 */
@Composable
fun TextInputWithButtonField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    @DrawableRes buttonIcon: Int,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonContentDescription: String? = null,
    buttonChecked: Boolean? = null,
    showButton: Boolean = true,
    buttonEnabled: Boolean = true,
    isError: Boolean = false,
    errorText: String? = null,
    helperText: String? = null,
    keyboardOptions: KeyboardOptions = DefaultKeyboardOptions,
    inputTransformation: InputTransformation? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }

    TextInputWithButtonField(
        state = rememberSyncedTextFieldState(value, onValueChange, interactionSource),
        label = label,
        buttonIcon = buttonIcon,
        onButtonClick = onButtonClick,
        modifier = modifier,
        buttonContentDescription = buttonContentDescription,
        buttonChecked = buttonChecked,
        showButton = showButton,
        buttonEnabled = buttonEnabled,
        isError = isError,
        errorText = errorText,
        helperText = helperText,
        keyboardOptions = keyboardOptions,
        inputTransformation = inputTransformation,
        interactionSource = interactionSource,
    )
}

@Composable
private fun InputButton(
    @DrawableRes icon: Int,
    contentDescription: String?,
    checked: Boolean?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    if (checked == null) {
        ActionIconButton(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            style = IconButtonStyle.Outlined,
            enabled = enabled,
        )
    } else {
        CheckableIconButton(
            icon = icon,
            contentDescription = contentDescription,
            checked = checked,
            onCheckedChange = { onClick() },
            enabled = enabled,
        )
    }
}

@ComponentPreviews
@Composable
private fun TextInputWithButtonFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                val textState = rememberTextFieldState("Hello ")
                TextInputWithButtonField(
                    state = textState,
                    label = "Action button",
                    buttonIcon = R.drawable.ds_ic_add,
                    onButtonClick = { textState.edit { insert(selection.end, "{counter}") } },
                )

                var repeatCount by remember { mutableStateOf("10") }
                var isInfinite by remember { mutableStateOf(false) }
                TextInputWithButtonField(
                    value = repeatCount,
                    onValueChange = { repeatCount = it },
                    label = "Toggle button",
                    buttonIcon = R.drawable.ds_ic_finger,
                    onButtonClick = { isInfinite = !isInfinite },
                    buttonChecked = isInfinite,
                    keyboardOptions = DefaultKeyboardOptions.copy(keyboardType = KeyboardType.Number),
                )

                TextInputWithButtonField(
                    value = "Value",
                    onValueChange = {},
                    label = "Disabled button",
                    buttonIcon = R.drawable.ds_ic_search,
                    onButtonClick = {},
                    buttonEnabled = false,
                )

                TextInputWithButtonField(
                    value = "",
                    onValueChange = {},
                    label = "In error",
                    buttonIcon = R.drawable.ds_ic_finger,
                    onButtonClick = {},
                    buttonChecked = false,
                    isError = true,
                    errorText = "Value can't be empty",
                )
            }
        }
    }
}
