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
package com.buzbuz.smartautoclicker.feature.backup.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.appbar.AppTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.R
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupButtonHeight
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupContentMaxWidth
import com.buzbuz.smartautoclicker.feature.backup.ui.common.BackupNote

/** Entry point of the backup: lets the user choose between exporting and importing scenarios. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackupHomeScreen(
    onNavigateUp: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { AppTopBar(title = stringResource(R.string.backup_home_title), onNavigateUp = onNavigateUp) },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = BackupContentMaxWidth)
                    .fillMaxWidth()
                    .padding(
                        start = KlickrTheme.spacing.l,
                        end = KlickrTheme.spacing.l,
                        top = KlickrTheme.spacing.s,
                        bottom = KlickrTheme.spacing.xl,
                    ),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                Text(
                    text = stringResource(R.string.backup_home_intro),
                    modifier = Modifier.padding(
                        start = KlickrTheme.spacing.xs,
                        end = KlickrTheme.spacing.xs,
                        bottom = KlickrTheme.spacing.xs,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BackupActionCard(
                    icon = R.drawable.backup_ic_upload,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    title = stringResource(R.string.backup_home_export_title),
                    description = stringResource(R.string.backup_home_export_desc),
                ) {
                    Button(onClick = onExportClick, modifier = ButtonModifier) {
                        Text(text = stringResource(R.string.backup_home_export_button))
                    }
                }
                BackupActionCard(
                    icon = R.drawable.backup_ic_import,
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    title = stringResource(R.string.backup_home_import_title),
                    description = stringResource(R.string.backup_home_import_desc),
                ) {
                    OutlinedButton(onClick = onImportClick, modifier = ButtonModifier) {
                        Text(text = stringResource(R.string.backup_home_import_button))
                    }
                }
                BackupNote(
                    icon = R.drawable.backup_ic_info,
                    text = stringResource(R.string.backup_home_size_note),
                    modifier = Modifier.padding(
                        start = KlickrTheme.spacing.xs,
                        end = KlickrTheme.spacing.xs,
                        top = KlickrTheme.spacing.s,
                    ),
                )
            }
        }
    }
}

/** `[icon] title and description`, with the [button] below. */
@Composable
private fun BackupActionCard(
    @DrawableRes icon: Int,
    iconContainerColor: Color,
    iconColor: Color,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    button: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
                Box(
                    modifier = Modifier
                        .size(CardIconContainerSize)
                        .background(iconContainerColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painter = painterResource(icon), contentDescription = null, tint = iconColor)
                }
                Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            button()
        }
    }
}

private val CardPadding = 20.dp
private val CardIconContainerSize = 48.dp
private val ButtonModifier = Modifier.fillMaxWidth().heightIn(min = BackupButtonHeight)

@ScreenPreviews
@Composable
private fun BackupHomeScreenPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            BackupHomeScreen(onNavigateUp = {}, onExportClick = {}, onImportClick = {})
        }
    }
}
