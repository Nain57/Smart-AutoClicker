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
package com.buzbuz.smartautoclicker.feature.backup.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * Card showing the progress of a backup: title, [detail], progress bar and [footer].
 *
 * @param progress the progress, between 0 and 1. Null for an indeterminate progress.
 * @param progressDescription read by accessibility services for the progress bar.
 */
@Composable
internal fun BackupProgressCard(
    title: String,
    progress: Float?,
    progressDescription: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    footer: String? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(BackupCardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val progressModifier = Modifier
                .fillMaxWidth()
                .padding(vertical = KlickrTheme.spacing.xs)
                .semantics { contentDescription = progressDescription }
            if (progress == null) {
                LinearProgressIndicator(modifier = progressModifier)
            } else {
                val animatedProgress by animateFloatAsState(targetValue = progress.coerceIn(0f, 1f))
                LinearProgressIndicator(progress = { animatedProgress }, modifier = progressModifier)
            }

            if (footer != null) {
                Text(
                    text = footer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun BackupProgressCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                BackupProgressCard(
                    title = "Exporting...",
                    progress = 0.58f,
                    progressDescription = "Export progress",
                    detail = "Packing condition images · 18 of 31",
                    footer = "3 scenarios · 14 MB",
                )
                BackupProgressCard(title = "Reading backup...", progress = null, progressDescription = "Progress")
            }
        }
    }
}
