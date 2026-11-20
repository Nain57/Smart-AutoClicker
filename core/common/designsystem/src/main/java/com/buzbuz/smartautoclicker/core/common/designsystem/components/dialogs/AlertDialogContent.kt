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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.verticalScrollbar
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Content of an alert dialog, laid out as the Material 3 AlertDialog: the [title], the scrollable [text] and the
 * buttons, aligned at the end.
 *
 * Only the content: the overlay dialog window draws the container of the alerts. Material AlertDialog can't be used
 * in the overlays, as it opens its own window, requiring an Activity.
 */
@Composable
fun AlertDialogContent(
    title: String,
    text: String,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(KlickrTheme.spacing.xl),
    buttonsTopPadding: Dp = KlickrTheme.spacing.xl,
) {
    val scrollState = rememberScrollState()

    AlertDialogContent(
        title = title,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        contentPadding = contentPadding,
        buttonsTopPadding = buttonsTopPadding,
    ) {
        Text(
            text = text,
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScrollbar(
                    scrollState = scrollState,
                    color = MaterialTheme.colorScheme.outline,
                    endMargin = SCROLLBAR_END_MARGIN,
                )
                .verticalScroll(scrollState),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Content of an alert dialog with a custom [content] between the [title] and the buttons, see the text based
 * [AlertDialogContent].
 */
@Composable
fun AlertDialogContent(
    title: String,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(KlickrTheme.spacing.xl),
    buttonsTopPadding: Dp = KlickrTheme.spacing.xl,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.padding(contentPadding)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(Modifier.height(KlickrTheme.spacing.l))

        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
            content()
        }

        Spacer(Modifier.height(buttonsTopPadding))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            if (dismissButton != null) {
                dismissButton()
                Spacer(Modifier.width(KlickrTheme.spacing.s))
            }
            confirmButton()
        }
    }
}

/** Negative to keep the scrollbar in the padding of the dialog, away from the text. */
private val SCROLLBAR_END_MARGIN: Dp = (-12).dp

@ComponentPreviews
@Composable
private fun AlertDialogContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(
            modifier = Modifier.width(320.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            AlertDialogContent(
                title = "Warning",
                text = "Something went wrong while saving the scenario.",
                confirmButton = { TextButton(onClick = {}) { Text("Modify") } },
                dismissButton = { TextButton(onClick = {}) { Text("Cancel") } },
            )
        }
    }
}
