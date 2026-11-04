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
package com.buzbuz.smartautoclicker.core.common.quality.ui

import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.base.extensions.safeStartWebBrowserActivity
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.quality.R

/**
 * Displays the dialog of the troubleshooting flow started with the QualityRepository.
 * Must be in the content of all activities starting such a flow.
 */
@Composable
fun AccessibilityTroubleshootingDialogHost() {
    AccessibilityTroubleshootingDialogs(viewModel = hiltViewModel())
}

@Composable
private fun AccessibilityTroubleshootingDialogs(viewModel: AccessibilityTroubleshootingViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    when (uiState) {
        AccessibilityTroubleshootingUiState.Hidden -> Unit

        AccessibilityTroubleshootingUiState.Visible -> Dialog(onDismissRequest = viewModel::onDialogClosed) {
            AccessibilityTroubleshootingDialog(
                onOpenWebsiteClicked = dropUnlessResumed { context.safeStartWebBrowserActivity(DONT_KILL_MY_APP_URL) },
                onUnderstoodClicked = dropUnlessResumed(block = viewModel::onDialogClosed),
            )
        }
    }
}

@Composable
private fun AccessibilityTroubleshootingDialog(
    onOpenWebsiteClicked: () -> Unit,
    onUnderstoodClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        AlertDialogContent(
            title = stringResource(R.string.dialog_title_permission_issue),
            text = stringResource(R.string.message_accessibility_issues),
            confirmButton = {
                TextButton(onClick = onUnderstoodClicked) {
                    Text(text = stringResource(R.string.button_understood))
                }
            },
            dismissButton = {
                TextButton(onClick = onOpenWebsiteClicked) {
                    Text(text = stringResource(R.string.button_open_dont_kill_my_app))
                }
            },
        )
    }
}

@ComponentPreviews
@Composable
private fun AccessibilityTroubleshootingDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        AccessibilityTroubleshootingDialog(
            onOpenWebsiteClicked = {},
            onUnderstoodClicked = {},
        )
    }
}

private const val DONT_KILL_MY_APP_URL = "https://dontkillmyapp.com?app=Klick%27r"
