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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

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
    val isSmart = item is ScenarioItem.Smart
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .size(IconContainerSize)
            .then(
                when {
                    item.isEmpty -> Modifier.dashedCircle(colors.outline)
                    isSmart -> Modifier.background(colors.primaryContainer, CircleShape)
                    else -> Modifier.background(colors.tertiaryContainer, CircleShape)
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (isSmart) R.drawable.ic_scenario_smart else R.drawable.ic_scenario_dumb),
            contentDescription = null,
            modifier = Modifier.size(IconSize),
            tint = when {
                item.isEmpty -> colors.onSurfaceVariant
                isSmart -> colors.onPrimaryContainer
                else -> colors.onTertiaryContainer
            },
        )

        if (tileSlot != null) {
            TileBadge(
                slot = tileSlot,
                rowColor = rowColor,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = BadgeOffset, y = BadgeOffset),
            )
        }
    }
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

private fun Modifier.dashedCircle(color: Color): Modifier = drawBehind {
    val strokeWidth = DashedStrokeWidth.toPx()
    val dashLength = DashLength.toPx()

    drawCircle(
        color = color,
        radius = (size.minDimension - strokeWidth) / 2,
        style = Stroke(
            width = strokeWidth,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLength, dashLength)),
        ),
    )
}

private val IconContainerSize = 40.dp
private val IconSize = 22.dp
private val BadgeSize = 20.dp
private val BadgeRingWidth = 2.dp
private val BadgeOffset = 5.dp
private val DashedStrokeWidth = 1.5.dp
private val DashLength = 3.dp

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
