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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.automation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationApp
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getTexts

/** The message exchanged with an automation app, with what is needed for this app to be used. */
@Composable
internal fun AutomationAppContent(
    uiState: AutomationAppUiState,
    onMessageChanged: (String) -> Unit,
    onFixClicked: (AutomationAppStatus) -> Unit,
    onCopyClicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
    ) {
        uiState.problem?.let { problem ->
            AutomationStatusBanner(
                status = problem,
                appName = stringResource(uiState.nameRes),
                onFixClicked = { onFixClicked(problem) },
            )
        }

        AutomationMessageField(
            message = uiState.message,
            onMessageChanged = onMessageChanged,
            label = stringResource(uiState.texts.messageLabelRes),
            rule = stringResource(uiState.texts.messageRuleRes),
            isError = uiState.messageError,
            messageGroups = uiState.messageGroups,
        )

        val instructionRes = uiState.texts.actionInstructionRes
        if (instructionRes != null && uiState.klickrAction != null) {
            KlickrActionCard(
                instructionHtml = stringResource(instructionRes),
                action = uiState.klickrAction,
                onCopyClicked = { onCopyClicked(uiState.klickrAction) },
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun AutomationAppContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            AutomationAppContent(
                uiState = previewAutomationAppUiState,
                onMessageChanged = {},
                onFixClicked = {},
                onCopyClicked = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}

internal val previewAutomationAppUiState = AutomationAppUiState(
    app = AutomationApp.MACRODROID,
    nameRes = AutomationApp.MACRODROID.getTexts().nameRes,
    texts = AutomationApp.MACRODROID.getTexts().reception,
    problem = AutomationAppStatus.NotInstalled("com.example.app"),
    message = "door_open",
    messageError = false,
    messageGroups = null,
    klickrAction = "com.buzbuz.smartautoclicker.event.door_open",
)
