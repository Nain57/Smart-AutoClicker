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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.automation.AutomationAppContent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.automation.previewAutomationAppUiState

/** The content of the [IntentDialog] for a message sent to an automation app. */
@Composable
internal fun AutomationAppIntentContent(
    uiState: IntentContentUiState.App,
    onMessageChanged: (String) -> Unit,
    onFixClicked: (AutomationAppStatus) -> Unit,
    onCopyClicked: (String) -> Unit,
    onExtraClicked: (IntentExtra<out Any>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
    ) {
        AutomationAppContent(
            uiState = uiState.app,
            onMessageChanged = onMessageChanged,
            onFixClicked = onFixClicked,
            onCopyClicked = onCopyClicked,
        )

        IntentExtrasCard(
            extras = uiState.extras,
            onExtraClicked = onExtraClicked,
            description = uiState.app.texts.extrasDescriptionRes?.let { stringResource(it) },
        )
    }
}

@ComponentPreviews
@Composable
private fun AutomationAppIntentContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            AutomationAppIntentContent(
                uiState = IntentContentUiState.App(
                    app = previewAutomationAppUiState,
                    extras = listOf(previewIntentExtraItem),
                ),
                onMessageChanged = {},
                onFixClicked = {},
                onCopyClicked = {},
                onExtraClicked = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
