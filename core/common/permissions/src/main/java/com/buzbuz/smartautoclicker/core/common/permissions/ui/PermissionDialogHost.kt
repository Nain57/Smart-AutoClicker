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
package com.buzbuz.smartautoclicker.core.common.permissions.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.permissions.R

/**
 * Displays the dialogs of the permissions flow started with the PermissionsController.
 * Must be in the content of all activities starting such a flow.
 */
@Composable
fun PermissionDialogHost() {
    PermissionDialogs(viewModel = hiltViewModel())
}

@Composable
private fun PermissionDialogs(viewModel: PermissionDialogViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = viewModel::onAndroidPermissionResult,
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResumed(context) }

    when (val state = uiState) {
        PermissionDialogUiState.Hidden -> Unit

        is PermissionDialogUiState.Request -> Dialog(onDismissRequest = viewModel::onDenyPermissionClicked) {
            PermissionRequestDialog(
                uiState = state,
                onRequestClicked = dropUnlessResumed {
                    viewModel.onRequestPermissionClicked(context, permissionLauncher)
                },
                onDenyClicked = dropUnlessResumed(block = viewModel::onDenyPermissionClicked),
            )
        }

        PermissionDialogUiState.MandatoryDenied -> Dialog(onDismissRequest = viewModel::onMandatoryDeniedAcknowledged) {
            MandatoryDeniedDialog(onAcknowledged = dropUnlessResumed(block = viewModel::onMandatoryDeniedAcknowledged))
        }
    }
}

@Composable
private fun PermissionRequestDialog(
    uiState: PermissionDialogUiState.Request,
    onRequestClicked: () -> Unit,
    onDenyClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        AlertDialogContent(
            title = stringResource(uiState.titleRes),
            text = stringResource(uiState.descriptionRes),
            confirmButton = {
                TextButton(onClick = onRequestClicked) {
                    Text(text = stringResource(R.string.button_request_permission))
                }
            },
            dismissButton = {
                TextButton(onClick = onDenyClicked) {
                    Text(text = stringResource(R.string.button_deny))
                }
            },
        )
    }
}

@Composable
private fun MandatoryDeniedDialog(
    onAcknowledged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        AlertDialogContent(
            title = stringResource(R.string.dialog_title_permission_mandatory_denied),
            text = stringResource(R.string.message_permission_mandatory_denied),
            confirmButton = {
                TextButton(onClick = onAcknowledged) {
                    Text(text = stringResource(android.R.string.ok))
                }
            },
        )
    }
}

@ComponentPreviews
@Composable
private fun PermissionRequestDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        PermissionRequestDialog(
            uiState = PermissionDialogUiState.Request(
                titleRes = R.string.dialog_title_permission_accessibility,
                descriptionRes = R.string.message_permission_desc_accessibility,
            ),
            onRequestClicked = {},
            onDenyClicked = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun MandatoryDeniedDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        MandatoryDeniedDialog(onAcknowledged = {})
    }
}
