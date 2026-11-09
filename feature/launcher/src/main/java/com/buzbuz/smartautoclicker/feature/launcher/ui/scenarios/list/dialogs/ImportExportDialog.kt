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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.dialogs

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/** Let the user choose between importing and exporting scenarios. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImportExportDialog(
    onImportClick: () -> Unit,
    onExportClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicAlertDialog(onDismissRequest = onDismiss, modifier = modifier) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            ImportExportDialogContent(onImportClick = onImportClick, onExportClick = onExportClick)
        }
    }
}

@Composable
private fun ImportExportDialogContent(
    onImportClick: () -> Unit,
    onExportClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = KlickrTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.dialog_title_backup),
            modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l),
            style = KlickrTheme.typography.topBarTitle,
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = KlickrTheme.spacing.l))

        Text(
            text = stringResource(R.string.message_backup),
            modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Column(
            modifier = Modifier.padding(
                start = KlickrTheme.spacing.l,
                end = KlickrTheme.spacing.l,
                top = KlickrTheme.spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            BackupButton(
                text = stringResource(R.string.button_import),
                icon = R.drawable.ic_backup_load,
                onClick = onImportClick,
            )
            BackupButton(
                text = stringResource(R.string.button_export),
                icon = R.drawable.ds_ic_save,
                onClick = onExportClick,
            )
        }
    }
}

@Composable
private fun BackupButton(text: String, @DrawableRes icon: Int, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(text = text, maxLines = 1)
    }
}

@ComponentPreviews
@Composable
private fun ImportExportDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ImportExportDialog(onImportClick = {}, onExportClick = {}, onDismiss = {})
    }
}
