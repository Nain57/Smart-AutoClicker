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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers

import android.content.res.Configuration
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SliderField
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Horizontal divider between two stacked fields.
 * It has no horizontal inset: the padding of the [ContentCard] already aligns it with the fields.
 */
@Composable
fun HorizontalFieldDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier.padding(top = KlickrTheme.spacing.s, bottom = KlickrTheme.spacing.xs))
}

/**
 * Vertical divider between two fields side by side.
 * It fills the height of its parent, so the parent [Row] must have a bounded height, such as [IntrinsicSize.Min].
 */
@Composable
fun VerticalFieldDivider(modifier: Modifier = Modifier) {
    VerticalDivider(
        modifier = modifier.padding(vertical = KlickrTheme.spacing.s, horizontal = KlickrTheme.spacing.l),
    )
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FieldDividerPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ContentCard(modifier = Modifier.padding(KlickrTheme.spacing.l)) {
                SliderField(title = "First field", value = 4f, onValueChange = {}, valueRange = 0f..20f)
                HorizontalFieldDivider()
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    SliderField(
                        title = "Left",
                        value = 4f,
                        onValueChange = {},
                        valueRange = 0f..20f,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalFieldDivider()
                    SliderField(
                        title = "Right",
                        value = 10f,
                        onValueChange = {},
                        valueRange = 0f..20f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
