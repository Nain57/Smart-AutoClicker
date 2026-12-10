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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.lists

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.CardStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * Title of a group of fields, such as a section of the settings, preceded by an icon in a tinted circle,
 * all in a filled card. The card content start padding matches the fields one, so the icon aligns with their titles.
 */
@Composable
fun SectionHeader(
    title: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
) {
    ContentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = KlickrTheme.spacing.l, bottom = KlickrTheme.spacing.m)
            .semantics(mergeDescendants = true) { heading() },
        style = CardStyle.Filled,
        contentPadding = PaddingValues(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(IconContainerSize)
                    .background(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(IconSize),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            Text(
                text = title,
                modifier = Modifier.padding(start = KlickrTheme.spacing.m),
                color = MaterialTheme.colorScheme.onSurface,
                style = KlickrTheme.typography.sectionHeader,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val IconContainerSize = 32.dp
private val IconSize = 18.dp

@ComponentPreviews
@Composable
private fun SectionHeaderPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                SectionHeader(title = "Section title", icon = R.drawable.ds_ic_settings)
                SectionHeader(
                    title = "Section with a very long title that doesn't fit on a single line",
                    icon = R.drawable.ds_ic_help,
                )
            }
        }
    }
}
