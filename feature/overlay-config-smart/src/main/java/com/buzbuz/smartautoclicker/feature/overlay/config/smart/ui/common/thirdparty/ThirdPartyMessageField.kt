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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputWithButtonField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.rememberSyncedTextFieldState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * The message exchanged with a third party app.
 * @param messageGroups the messages the user can pick from, null if they can only be typed.
 */
@Composable
internal fun ThirdPartyMessageField(
    message: String,
    onMessageChanged: (String) -> Unit,
    label: String,
    rule: String,
    isError: Boolean,
    messageGroups: List<ThirdPartyMessageGroup>?,
    modifier: Modifier = Modifier,
) {
    var isPickerExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val fieldState = rememberSyncedTextFieldState(message, onMessageChanged, interactionSource)

    Box(modifier = modifier, contentAlignment = Alignment.BottomEnd) {
        TextInputWithButtonField(
            state = fieldState,
            label = label,
            buttonIcon = R.drawable.ds_ic_search,
            buttonContentDescription = stringResource(R.string.content_desc_third_party_message_picker),
            onButtonClick = { isPickerExpanded = true },
            showButton = messageGroups != null,
            isError = isError,
            helperText = rule,
            interactionSource = interactionSource,
        )

        DropdownMenu(
            expanded = isPickerExpanded && messageGroups != null,
            onDismissRequest = { isPickerExpanded = false },
        ) {
            messageGroups?.forEach { group ->
                ThirdPartyMessageGroupItems(
                    group = group,
                    selectedMessage = message,
                    onMessageSelected = { selectedMessage ->
                        isPickerExpanded = false
                        // The field isn't synchronized while it is focused
                        fieldState.setTextAndPlaceCursorAtEnd(selectedMessage)
                    },
                )
            }
        }
    }
}

@Composable
private fun ThirdPartyMessageGroupItems(
    group: ThirdPartyMessageGroup,
    selectedMessage: String,
    onMessageSelected: (String) -> Unit,
) {
    if (group.name != null) {
        Text(
            text = group.name,
            modifier = Modifier
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.s)
                .semantics { heading() },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }

    group.messages.forEach { message ->
        DropdownMenuItem(
            text = { Text(text = message) },
            onClick = { onMessageSelected(message) },
            trailingIcon =
                if (message == selectedMessage) {
                    { Icon(painterResource(R.drawable.ds_ic_confirm), contentDescription = null) }
                } else null,
        )
    }
}

@ComponentPreviews
@Composable
private fun ThirdPartyMessageFieldPreview() {
    val group = ThirdPartyMessageGroup("Home", listOf("Morning routine", "Night mode"))

    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                ThirdPartyMessageField(
                    message = "Morning routine",
                    onMessageChanged = {},
                    label = "Task",
                    rule = "The name of the task in Tasker",
                    isError = false,
                    messageGroups = listOf(group),
                )
                ThirdPartyMessageGroupItems(
                    group = group,
                    selectedMessage = "Morning routine",
                    onMessageSelected = {},
                )
                ThirdPartyMessageField(
                    message = "door open",
                    onMessageChanged = {},
                    label = "Event name",
                    rule = "Letters, digits and _ only",
                    isError = true,
                    messageGroups = null,
                )
            }
        }
    }
}
