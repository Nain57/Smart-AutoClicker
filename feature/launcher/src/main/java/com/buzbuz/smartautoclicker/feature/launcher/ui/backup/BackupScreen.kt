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
package com.buzbuz.smartautoclicker.feature.launcher.ui.backup

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.Log
import android.widget.Toast

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.R

/**
 * Imports or exports scenarios, as defined by its [BackupRoute].
 *
 * @param onDismiss closes the dialog. Called by the user, before the backup starts or once it is over.
 */
@Composable
fun BackupScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val fileSelectionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        result.data?.data?.let(viewModel::startBackup)
    }

    BackupDialog(
        uiState = uiState,
        onSelectFileClicked = {
            try {
                fileSelectionLauncher.launch(
                    if (uiState.isImport) createBackupRestorationFileSelectionIntent()
                    else createBackupFileCreationIntent()
                )
            } catch (_: ActivityNotFoundException) {
                Log.e(TAG, "No application found to load/save a zip file.")
                Toast.makeText(context, R.string.message_backup_error_no_zip_app, Toast.LENGTH_LONG).show()
            }
        },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        modifier = modifier,
    )
}

@Composable
internal fun BackupDialog(
    uiState: BackupUiState,
    onSelectFileClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        AlertDialogContent(
            title = stringResource(
                if (uiState.isImport) R.string.dialog_title_import_backup else R.string.dialog_title_create_backup
            ),
            confirmButton = {
                TextButton(onClick = onDismissClicked, enabled = uiState.canBeClosed) {
                    Text(text = stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissClicked, enabled = uiState.canBeCancelled) {
                    Text(text = stringResource(android.R.string.cancel))
                }
            },
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BackupStatusIcon(uiState = uiState)

                Spacer(Modifier.height(KlickrTheme.spacing.xl))

                if (uiState.step == BackupStep.FileSelection) {
                    OutlinedButton(onClick = onSelectFileClicked, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(
                                if (uiState.isImport) R.string.item_title_backup_import_select_file
                                else R.string.item_title_backup_create_select_file
                            ),
                            maxLines = 1,
                        )
                    }
                } else {
                    BackupStatusText(text = uiState.statusText())
                }

                if ((uiState.step as? BackupStep.Completed)?.compatWarning == true) {
                    Spacer(Modifier.height(KlickrTheme.spacing.xl))
                    BackupStatusText(text = stringResource(R.string.message_backup_import_compatibility))
                }
            }
        }
    }
}

@Composable
private fun BackupStatusIcon(uiState: BackupUiState) {
    Box(modifier = Modifier.size(StatusIconSize), contentAlignment = Alignment.Center) {
        when (uiState.step) {
            is BackupStep.Loading,
            BackupStep.Verification -> CircularProgressIndicator(modifier = Modifier.fillMaxSize())

            else -> Icon(
                painter = painterResource(uiState.statusIcon()),
                contentDescription = stringResource(R.string.content_desc_backup_state),
                modifier = Modifier.fillMaxSize(),
                tint = uiState.statusIconTint(),
            )
        }
    }
}

@Composable
private fun BackupStatusText(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KlickrTheme.spacing.s),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
}

/** True if the completed backup requires the attention of the user. */
private fun BackupStep.Completed.hasWarning(isImport: Boolean): Boolean =
    compatWarning || (isImport && failureCount > 0)

@DrawableRes
private fun BackupUiState.statusIcon(): Int =
    when (val step = step) {
        BackupStep.Error -> R.drawable.img_error
        is BackupStep.Completed ->
            if (step.hasWarning(isImport)) R.drawable.img_warning
            else R.drawable.img_success
        else ->
            if (isImport) R.drawable.img_load
            else R.drawable.img_save
    }

@Composable
private fun BackupUiState.statusIconTint(): Color =
    when (val step = step) {
        BackupStep.Error -> MaterialTheme.colorScheme.error
        is BackupStep.Completed ->
            if (step.hasWarning(isImport)) MaterialTheme.colorScheme.tertiary
            else MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

@Composable
private fun BackupUiState.statusText(): String =
    when (val step = step) {
        BackupStep.FileSelection -> ""
        is BackupStep.Loading ->
            if (isImport) stringResource(R.string.message_backup_import_progress, step.progress)
            else stringResource(R.string.message_backup_create_progress, step.progress, step.maxProgress)
        BackupStep.Verification -> stringResource(R.string.message_backup_import_verification)
        BackupStep.Error ->
            if (isImport) stringResource(R.string.message_backup_import_error)
            else stringResource(R.string.message_backup_create_error)
        is BackupStep.Completed -> when {
            !isImport -> stringResource(R.string.message_backup_create_completed)
            step.failureCount == 0 -> stringResource(R.string.message_backup_import_completed, step.successCount)
            else -> stringResource(
                R.string.message_backup_import_completed_with_error,
                step.successCount,
                step.failureCount,
            )
        }
    }

private fun createBackupFileCreationIntent(): Intent =
    Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = MIME_TYPE_ZIP
        putExtra(Intent.EXTRA_TITLE, BACKUP_FILE_NAME)
    }

private fun createBackupRestorationFileSelectionIntent(): Intent =
    Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = MIME_TYPE_ZIP
    }

@ComponentPreviews
@Composable
private fun BackupDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        BackupDialog(
            uiState = BackupUiState(
                isImport = true,
                step = BackupStep.Completed(successCount = 4, failureCount = 1, compatWarning = true),
            ),
            onSelectFileClicked = {},
            onDismissClicked = {},
        )
    }
}

private val StatusIconSize = 72.dp

private const val MIME_TYPE_ZIP = "application/zip"
private const val BACKUP_FILE_NAME = "SmartAutoClicker-Backup.zip"
private const val TAG = "BackupScreen"
