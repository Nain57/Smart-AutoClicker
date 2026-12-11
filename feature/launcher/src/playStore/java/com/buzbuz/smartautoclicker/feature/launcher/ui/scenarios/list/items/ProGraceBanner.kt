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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.ui.composable.pro.ProHelpDialog
import com.buzbuz.smartautoclicker.core.ui.R as UiR
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ProGraceReminderUiState

import java.text.DateFormat
import java.util.Date

/** Warns that Google Play can't find the Pro purchase, and that Pro will end at the end of the grace period. */
@Composable
internal fun ProGraceBanner(
    reminder: ProGraceReminderUiState,
    onSettingsClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val graceEndDate = dateFormat.format(Date(reminder.graceEndMs))
    val buttonColors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer)
    var showHelp by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = modifier.padding(bottom = KlickrTheme.spacing.s),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = KlickrTheme.spacing.l, end = KlickrTheme.spacing.s, top = KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.field_pro_grace_period_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.field_pro_grace_period_desc, graceEndDate),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = KlickrTheme.spacing.s),
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs, Alignment.End),
            ) {
                TextButton(onClick = onDismissClick, colors = buttonColors) {
                    Text(stringResource(R.string.button_pro_grace_dismiss))
                }
                TextButton(onClick = onSettingsClick, colors = buttonColors) {
                    Text(stringResource(R.string.button_pro_grace_settings))
                }
                TextButton(onClick = { showHelp = true }, colors = buttonColors) {
                    Text(stringResource(UiR.string.button_pro_help))
                }
            }
        }
    }

    if (showHelp) {
        ProHelpDialog(onDismiss = { showHelp = false })
    }
}

@ComponentPreviews
@Composable
private fun ProGraceBannerPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ProGraceBanner(
                reminder = ProGraceReminderUiState(graceEndMs = 1_760_000_000_000),
                onSettingsClick = {},
                onDismissClick = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
