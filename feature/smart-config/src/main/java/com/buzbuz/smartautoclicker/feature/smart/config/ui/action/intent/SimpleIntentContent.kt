/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.intent

import android.content.res.Configuration
import android.graphics.drawable.Drawable

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.graphics.drawable.toBitmap

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/** The [IntentPage.SIMPLE] page of the [IntentDialog], starting an application. */
@Composable
internal fun SimpleIntentContent(
    uiState: IntentUiState,
    onNameChanged: (String) -> Unit,
    onApplicationClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
    ) {
        TextInputField(
            value = uiState.name,
            onValueChange = onNameChanged,
            label = stringResource(R.string.generic_name),
            isError = uiState.nameError,
            inputTransformation = InputTransformation.maxLength(integerResource(R.integer.name_max_length)),
        )

        ContentCard(modifier = Modifier.fillMaxWidth()) {
            val application = uiState.application
            if (application == null) {
                SelectorField(
                    title = stringResource(R.string.field_application_selection_title),
                    onClick = onApplicationClicked,
                    description = FieldDescription.Single(stringResource(R.string.field_application_selection_desc)),
                    isError = uiState.componentNameError,
                )
            } else {
                SelectorField(
                    title = application.name,
                    onClick = onApplicationClicked,
                    description = FieldDescription.Single(application.componentName.packageName),
                    icon = { ApplicationIcon(application.icon) },
                )
            }
        }
    }
}

@Composable
private fun ApplicationIcon(icon: Drawable) {
    val bitmap = remember(icon) { icon.toBitmap().asImageBitmap() }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        modifier = Modifier.size(KlickrTheme.dimensions.dialogChoiceIconSize),
    )
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SimpleIntentContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            SimpleIntentContent(
                uiState = previewIntentUiState,
                onNameChanged = {},
                onApplicationClicked = {},
            )
        }
    }
}

internal val previewIntentUiState = IntentUiState(
    canBeSaved = false,
    name = "Start application",
    nameError = false,
    isAdvanced = false,
    application = null,
    sendingType = IntentSendingTypeDropdownItem(isBroadcast = false),
    intentAction = "android.intent.action.MAIN",
    intentActionError = false,
    flags = "335544320",
    componentName = "",
    componentNameError = true,
    extras = emptyList(),
)
