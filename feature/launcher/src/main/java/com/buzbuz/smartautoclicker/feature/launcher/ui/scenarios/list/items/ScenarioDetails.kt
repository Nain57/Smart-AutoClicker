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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.countText
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.maxDurationText
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

/** Details of a scenario: its content, then the actions on it. */
@Composable
internal fun ScenarioDetails(
    item: ScenarioItem,
    onRenameClick: () -> Unit,
    onCopyClick: () -> Unit,
    onTileClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = KlickrTheme.spacing.xxs, bottom = KlickrTheme.spacing.l),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (item.isEmpty) {
            EmptyScenarioInfo(
                text = stringResource(
                    when (item) {
                        is ScenarioItem.Smart -> R.string.message_scenario_smart_empty
                        is ScenarioItem.Dumb -> R.string.message_scenario_dumb_empty
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KlickrTheme.spacing.l),
            )
        } else {
            ChipRow {
                when (item) {
                    is ScenarioItem.Smart -> groupChips(item)
                    is ScenarioItem.Dumb -> actionChips(item)
                }
            }
        }

        ScenarioActionBar(
            isTileScenario = item.isTileScenario,
            onRenameClick = onRenameClick,
            onCopyClick = onCopyClick,
            onTileClick = onTileClick,
            onDeleteClick = onDeleteClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KlickrTheme.spacing.l),
        )
    }
}

/** Row of chips using the whole width of the scenario, fading at its end while it can be scrolled further. */
@Composable
private fun ChipRow(modifier: Modifier = Modifier, chips: LazyListScope.() -> Unit) {
    val listState = rememberLazyListState()

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .trailingFade(listState),
        state = listState,
        contentPadding = PaddingValues(horizontal = KlickrTheme.spacing.l),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = chips,
    )
}

private fun LazyListScope.groupChips(scenario: ScenarioItem.Smart) {
    items(items = scenario.groups, key = { group -> group.id.databaseId }) { group ->
        ScenarioGroupChip(name = group.name, eventCount = group.eventCount)
    }
}

private fun LazyListScope.actionChips(scenario: ScenarioItem.Dumb) {
    if (scenario.clickCount > 0) item(key = "clicks") {
        ScenarioIconChip(
            icon = R.drawable.ic_click_small,
            text = countText(R.plurals.item_scenario_click_count, scenario.clickCount.toLong()),
        )
    }
    if (scenario.swipeCount > 0) item(key = "swipes") {
        ScenarioIconChip(
            icon = R.drawable.ic_swipe_small,
            text = countText(R.plurals.item_scenario_swipe_count, scenario.swipeCount.toLong()),
        )
    }
    if (scenario.pauseCount > 0) item(key = "pauses") {
        ScenarioIconChip(
            icon = R.drawable.ic_wait_small,
            text = countText(R.plurals.item_scenario_pause_count, scenario.pauseCount.toLong()),
        )
    }
    if (scenario.maxDurationMin != null) item(key = "duration") {
        ScenarioIconChip(icon = R.drawable.ic_timer, text = maxDurationText(scenario.maxDurationMin))
    }
}

@Composable
private fun EmptyScenarioInfo(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, InfoShape)
            .padding(horizontal = KlickrTheme.spacing.m, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add_circle),
            contentDescription = null,
            modifier = Modifier.size(InfoIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Modifier.trailingFade(listState: LazyListState): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (!listState.canScrollForward) return@drawWithContent

            val fadeWidth = FadeWidth.toPx()
            val isLtr = layoutDirection == LayoutDirection.Ltr
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startX = if (isLtr) size.width - fadeWidth else fadeWidth,
                    endX = if (isLtr) size.width else 0f,
                ),
                blendMode = BlendMode.DstIn,
            )
        }

private val InfoShape = RoundedCornerShape(12.dp)
private val InfoIconSize = 20.dp
private val FadeWidth = 40.dp

@ComponentPreviews
@Composable
private fun ScenarioDetailsPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column {
                val items = listOf(
                    previewSmartScenarioItem(id = 1, isTileScenario = true),
                    previewDumbScenarioItem(id = 2),
                    previewEmptySmartScenarioItem(id = 3),
                    previewEmptyDumbScenarioItem(id = 4),
                )
                items.forEach { item ->
                    ScenarioDetails(
                        item = item,
                        onRenameClick = {},
                        onCopyClick = {},
                        onTileClick = {},
                        onDeleteClick = {},
                    )
                }
            }
        }
    }
}
