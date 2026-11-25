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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getTexts

/** The message exchanged with a third party app, with what is needed for this app to be used. */
@Composable
internal fun ThirdPartyAppContent(
    uiState: ThirdPartyAppUiState,
    onMessageChanged: (String) -> Unit,
    onPickMessageClicked: () -> Unit,
    onFixClicked: (ThirdPartyAppStatus) -> Unit,
    onCopyClicked: (String) -> Unit,
    onOpenAppClicked: (packageName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
    ) {
        uiState.problem?.let { problem ->
            ThirdPartyStatusBanner(
                status = problem,
                appName = stringResource(uiState.nameRes),
                onFixClicked = { onFixClicked(problem) },
            )
        }

        ThirdPartyMessageField(
            message = uiState.message,
            onMessageChanged = onMessageChanged,
            label = stringResource(uiState.texts.messageLabelRes),
            rule = stringResource(uiState.texts.messageRuleRes),
            isError = uiState.messageError,
            canPickMessage = uiState.messageGroups.isNotEmpty(),
            onPickMessageClicked = onPickMessageClicked,
        )

        if (uiState.klickrAction != null) {
            KlickrActionCard(
                stepsHtml = uiState.texts.actionStepsRes.map { stepRes -> stringResource(stepRes) },
                action = uiState.klickrAction,
                appName = stringResource(uiState.nameRes),
                onCopyClicked = { onCopyClicked(uiState.klickrAction) },
                onOpenAppClicked = uiState.installedPackage?.let { packageName -> { onOpenAppClicked(packageName) } },
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun ThirdPartyAppContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ThirdPartyAppContent(
                uiState = previewThirdPartyAppUiState,
                onMessageChanged = {},
                onPickMessageClicked = {},
                onFixClicked = {},
                onCopyClicked = {},
                onOpenAppClicked = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}

internal val previewThirdPartyAppUiState = ThirdPartyAppUiState(
    app = ThirdPartyApp.MACRODROID,
    nameRes = ThirdPartyApp.MACRODROID.getTexts().nameRes,
    texts = ThirdPartyApp.MACRODROID.getTexts().reception,
    problem = ThirdPartyAppStatus.NotInstalled("com.example.app"),
    message = "door_open",
    messageError = false,
    messageGroups = emptyList(),
    klickrAction = "com.buzbuz.smartautoclicker.event.door_open",
    installedPackage = null,
)
