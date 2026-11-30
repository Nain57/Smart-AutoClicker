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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioTypeAvatar
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

/**
 * Icon for the type of a scenario, dashed when it is empty.
 *
 * @param rowColor the color behind the icon, used for the ring around the badge.
 * @param tileSlot the Quick Settings tile slot shown in a badge, null for no badge.
 */
@Composable
internal fun ScenarioTypeIcon(
    item: ScenarioItem,
    rowColor: Color,
    tileSlot: Int?,
    modifier: Modifier = Modifier,
) {
    ScenarioTypeAvatar(
        isSmart = item is ScenarioItem.Smart,
        isEmpty = item.isEmpty,
        modifier = modifier,
        badge = tileSlot?.let { slot -> { TileBadge(slot = slot, rowColor = rowColor) } },
    )
}

@Composable
private fun TileBadge(slot: Int, rowColor: Color, modifier: Modifier = Modifier) {
    val contentDescription = stringResource(R.string.content_desc_tile_slot, slot)

    Box(
        modifier = modifier
            .background(rowColor, CircleShape)
            .padding(BadgeRingWidth)
            .size(BadgeSize)
            .background(MaterialTheme.colorScheme.primary, CircleShape)
            .clearAndSetSemantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = slot.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
        )
    }
}

private val BadgeSize = 20.dp
private val BadgeRingWidth = 2.dp

@ComponentPreviews
@Composable
private fun ScenarioTypeIconPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Row(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                val items = listOf(
                    previewSmartScenarioItem(id = 1),
                    previewDumbScenarioItem(id = 2),
                    previewEmptySmartScenarioItem(id = 3),
                    previewEmptyDumbScenarioItem(id = 4),
                )
                items.forEachIndexed { index, item ->
                    ScenarioTypeIcon(
                        item = item,
                        rowColor = MaterialTheme.colorScheme.surface,
                        tileSlot = if (index % 2 == 0) index + 1 else null,
                    )
                }
            }
        }
    }
}
