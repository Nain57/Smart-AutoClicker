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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.applications.ApplicationIcon

/** The content of the [IntentDialog] for an intent starting an application. */
@Composable
internal fun StartAppIntentContent(
    uiState: IntentContentUiState.StartApp,
    onApplicationClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        val application = uiState.application
        if (application == null) {
            SelectorField(
                title = stringResource(R.string.field_application_selection_title),
                onClick = onApplicationClicked,
                description = FieldDescription.Single(stringResource(R.string.field_application_selection_desc)),
                isError = uiState.applicationError,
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

@ComponentPreviews
@Composable
private fun StartAppIntentContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            StartAppIntentContent(
                uiState = IntentContentUiState.StartApp(application = null, applicationError = true),
                onApplicationClicked = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
