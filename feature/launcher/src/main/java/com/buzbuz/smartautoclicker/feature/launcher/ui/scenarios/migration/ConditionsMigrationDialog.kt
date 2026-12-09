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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.migration

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.LoadableButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.AlertDialogContent
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * Migrates the legacy image conditions to the new format.
 *
 * @param onDismiss closes the dialog. Called by the user once the migration is finished.
 */
@Composable
fun ConditionsMigrationScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConditionsMigrationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ConditionsMigrationDialog(
        uiState = uiState,
        onStartClicked = viewModel::startMigration,
        onFinishClicked = dropUnlessResumed(block = onDismiss),
        modifier = modifier,
    )
}

@Composable
internal fun ConditionsMigrationDialog(
    uiState: ConditionsMigrationUiState,
    onStartClicked: () -> Unit,
    onFinishClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        AlertDialogContent(
            title = stringResource(R.string.dialog_condition_migration_title),
            confirmButton = {
                LoadableButton(
                    text = stringResource(uiState.migrationState.buttonText()),
                    onClick = when (uiState.migrationState) {
                        MigrationState.NOT_STARTED -> onStartClicked
                        MigrationState.STARTED -> ({})
                        MigrationState.FINISHED,
                        MigrationState.FINISHED_WITH_ERROR -> onFinishClicked
                    },
                    loading = uiState.migrationState == MigrationState.STARTED,
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.message_condition_migration_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(KlickrTheme.spacing.l))

                Text(
                    text = uiState.stateText(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ConditionsMigrationUiState.stateText(): String =
    when (migrationState) {
        MigrationState.NOT_STARTED,
        MigrationState.STARTED -> pluralStringResource(
            R.plurals.message_condition_migration_count,
            conditionsCount,
            conditionsCount,
        )
        MigrationState.FINISHED -> stringResource(R.string.message_condition_migration_success)
        MigrationState.FINISHED_WITH_ERROR -> stringResource(R.string.message_condition_migration_error)
    }

private fun MigrationState.buttonText(): Int =
    when (this) {
        MigrationState.NOT_STARTED -> R.string.button_condition_migration_start
        MigrationState.STARTED -> R.string.button_condition_migration_running
        MigrationState.FINISHED,
        MigrationState.FINISHED_WITH_ERROR -> R.string.button_condition_migration_finished
    }

@ComponentPreviews
@Composable
private fun ConditionsMigrationDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ConditionsMigrationDialog(
            uiState = ConditionsMigrationUiState(
                migrationState = MigrationState.NOT_STARTED,
                conditionsCount = 12,
            ),
            onStartClicked = {},
            onFinishClicked = {},
        )
    }
}
