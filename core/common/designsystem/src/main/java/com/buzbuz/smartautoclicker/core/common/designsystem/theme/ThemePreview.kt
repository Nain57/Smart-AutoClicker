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
package com.buzbuz.smartautoclicker.core.common.designsystem.theme

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ThemePreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                Text("Material", style = MaterialTheme.typography.titleMedium)
                Swatches(listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.error,
                    MaterialTheme.colorScheme.surfaceContainerLow,
                ))

                Text("Events", style = MaterialTheme.typography.titleMedium)
                Swatches(listOf(
                    KlickrTheme.colors.eventConditions,
                    KlickrTheme.colors.eventActions,
                    KlickrTheme.colors.eventState,
                    KlickrTheme.colors.eventTest,
                ))

                Text("Overlay", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier
                        .background(KlickrTheme.overlay.menuBackground, KlickrTheme.overlay.menuShape)
                        .padding(KlickrTheme.spacing.s),
                ) {
                    Text("Overlay text", style = KlickrTheme.overlay.text)
                }
            }
        }
    }
}

@Composable
private fun Swatches(colors: List<Color>) {
    Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs)) {
        colors.forEach { color ->
            Box(Modifier.size(KlickrTheme.dimensions.minTouchTarget).background(color, CircleShape))
        }
    }
}
