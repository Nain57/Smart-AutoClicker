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
package com.buzbuz.smartautoclicker.feature.backup.ui.importing

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.R

/** A short note under a scenario name: `[icon] text`, both in [color]. */
@Composable
internal fun ScenarioRowNote(
    @DrawableRes icon: Int,
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(NoteIconSize),
            tint = color,
        )
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** "⚠ Different screen size", under the name of a scenario created on a device with another screen size. */
@Composable
internal fun ScreenSizeMismatchLabel(modifier: Modifier = Modifier) {
    ScenarioRowNote(
        icon = R.drawable.backup_ic_warning,
        text = stringResource(R.string.backup_screen_size_mismatch),
        color = KlickrTheme.colors.warning,
        modifier = modifier,
    )
}

private val NoteIconSize = 14.dp

@ComponentPreviews
@Composable
private fun ScenarioRowNotePreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                ScreenSizeMismatchLabel()
                ScenarioRowNote(
                    icon = R.drawable.backup_ic_error,
                    text = stringResource(R.string.backup_import_newer_version),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
