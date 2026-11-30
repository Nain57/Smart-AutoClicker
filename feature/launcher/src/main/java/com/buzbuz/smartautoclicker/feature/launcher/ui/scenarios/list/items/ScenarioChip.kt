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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.numberText
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.R

/** Chip of an event group: `name [event count]`. */
@Composable
internal fun ScenarioGroupChip(
    name: String,
    eventCount: Int,
    modifier: Modifier = Modifier,
) {
    ScenarioChip(
        modifier = modifier,
        contentPadding = PaddingValues(start = 10.dp, end = 4.dp),
        contentSpacing = 6.dp,
    ) {
        ScenarioChipText(text = name, modifier = Modifier.widthIn(max = GroupNameMaxWidth))

        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                .defaultMinSize(minWidth = BadgeSize, minHeight = BadgeSize)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = numberText(eventCount.toLong()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Chip of a property of a scenario: `[icon] text`. */
@Composable
internal fun ScenarioIconChip(
    @DrawableRes icon: Int,
    text: String,
    modifier: Modifier = Modifier,
) {
    ScenarioChip(
        modifier = modifier,
        contentPadding = PaddingValues(start = 8.dp, end = 10.dp),
        contentSpacing = 4.dp,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(ChipIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ScenarioChipText(text = text)
    }
}

@Composable
private fun ScenarioChip(
    contentPadding: PaddingValues,
    contentSpacing: Dp,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, ChipShape)
            .heightIn(min = ChipHeight)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(contentSpacing),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun ScenarioChipText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private val ChipShape = RoundedCornerShape(8.dp)
private val ChipHeight = 28.dp
private val ChipIconSize = 16.dp
private val BadgeSize = 20.dp
private val GroupNameMaxWidth = 200.dp

@ComponentPreviews
@Composable
private fun ScenarioGroupChipPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Row(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ScenarioGroupChip(name = "Login", eventCount = 4)
                ScenarioGroupChip(name = "Empty", eventCount = 0)
                ScenarioGroupChip(name = "A very long name for an event group", eventCount = 1234)
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun ScenarioIconChipPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Row(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ScenarioIconChip(icon = R.drawable.ic_click_small, text = "8 clicks")
                ScenarioIconChip(icon = R.drawable.ic_timer, text = "Stops after 10 min")
            }
        }
    }
}
