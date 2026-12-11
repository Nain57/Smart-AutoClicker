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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter


import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager

import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputWithButtonField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.rememberSyncedTextFieldState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * A text field with a button inserting a counter reference at the cursor position.
 * The field loses the focus when the button is clicked, as a focused field doesn't display the updates of [text].
 *
 * @param onAddCounterClicked called with the cursor position in the text, where the counter should be inserted.
 */
@Composable
internal fun CounterReferenceTextField(
    text: String,
    label: String,
    maxLength: Int,
    onTextChanged: (String) -> Unit,
    onAddCounterClicked: (cursorIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val state = rememberSyncedTextFieldState(text, onTextChanged, interactionSource)

    TextInputWithButtonField(
        state = state,
        label = label,
        buttonIcon = R.drawable.ic_append_counter,
        onButtonClick = {
            val cursorIndex = state.selection.end
            focusManager.clearFocus()
            onAddCounterClicked(cursorIndex)
        },
        modifier = modifier,
        isError = isError,
        inputTransformation = InputTransformation.maxLengthReject(maxLength),
        interactionSource = interactionSource,
    )
}

@ComponentPreviews
@Composable
private fun CounterReferenceTextFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            CounterReferenceTextField(
                text = "Clicked {clicks} times",
                label = "Message",
                maxLength = 300,
                onTextChanged = {},
                onAddCounterClicked = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
