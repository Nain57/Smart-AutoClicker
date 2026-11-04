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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.verticalScrollbar
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Content of a dialog asking the user to act: the centered [title] above a divider, the centered [text], and two full
 * width stacked buttons, the filled primary one above the outlined secondary one.
 *
 * Only the content: the caller provides the container of the dialog.
 *
 * @param pinnedTitle true to keep the title visible when the content scrolls, false to scroll it with the content.
 */
@Composable
fun ActionDialogContent(
    title: String,
    text: String,
    primaryButtonText: String,
    onPrimaryButtonClicked: () -> Unit,
    secondaryButtonText: String,
    onSecondaryButtonClicked: () -> Unit,
    modifier: Modifier = Modifier,
    pinnedTitle: Boolean = false,
) {
    val scrollState = rememberScrollState()
    val scrollModifier = Modifier
        .verticalScrollbar(scrollState, MaterialTheme.colorScheme.outline, SCROLLBAR_VERTICAL_INSET)
        .verticalScroll(scrollState)

    Column(modifier = if (pinnedTitle) modifier else modifier.then(scrollModifier)) {
        Text(
            text = title,
            modifier = Modifier
                .fillMaxWidth()
                .padding(KlickrTheme.spacing.l),
            style = KlickrTheme.typography.topBarTitle,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        HorizontalDivider()

        Column(
            modifier = if (pinnedTitle) Modifier.weight(1f, fill = false).then(scrollModifier) else Modifier,
        ) {
            Text(
                text = text,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = KlickrTheme.spacing.l,
                        top = KlickrTheme.spacing.m + KlickrTheme.spacing.s,
                        end = KlickrTheme.spacing.l,
                        bottom = KlickrTheme.spacing.m,
                    ),
                style = KlickrTheme.typography.listItemDescription.copy(lineBreak = LineBreak.Paragraph),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onPrimaryButtonClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = KlickrTheme.spacing.xxl,
                        top = KlickrTheme.spacing.l,
                        end = KlickrTheme.spacing.xxl,
                        bottom = KlickrTheme.spacing.s,
                    ),
            ) {
                Text(text = primaryButtonText)
            }

            OutlinedButton(
                onClick = onSecondaryButtonClicked,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                border = BorderStroke(OUTLINED_BUTTON_BORDER_WIDTH, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = KlickrTheme.spacing.xxl,
                        end = KlickrTheme.spacing.xxl,
                        bottom = KlickrTheme.spacing.m,
                    ),
            ) {
                Text(text = secondaryButtonText)
            }
        }
    }
}

private val OUTLINED_BUTTON_BORDER_WIDTH = 1.dp
private val SCROLLBAR_VERTICAL_INSET = 16.dp

@ComponentPreviews
@Composable
private fun ActionDialogContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(
            modifier = Modifier.width(320.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            ActionDialogContent(
                title = "Permission required",
                text = "This permission is required to display the controls over the other applications.",
                primaryButtonText = "Request",
                onPrimaryButtonClicked = {},
                secondaryButtonText = "Deny",
                onSecondaryButtonClicked = {},
            )
        }
    }
}
