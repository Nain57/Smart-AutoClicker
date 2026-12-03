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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.Ref
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.getScenarioSection
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.scenarioSectionText
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.GridCell
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioRow
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioRowPosition
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioSortHeader
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.getFirstRows
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.getLastRows
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewDumbScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewSmartScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewSortItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item

import java.util.TimeZone

/**
 * Stays at the top of the list when its first item changes, and notifies when the sort row comes back (search closed).
 * By default, the grid keeps its first visible row in place and the items inserted above it can't be seen.
 */
@Composable
internal fun FirstItemChangedEffect(
    items: List<Item>?,
    gridState: LazyStaggeredGridState,
    onSortRowShown: () -> Unit,
) {
    val previousItems = remember { Ref<List<Item>>() }

    SideEffect {
        val previous = previousItems.value
        previousItems.value = items

        // Nothing to do once loaded: the scroll position might have been restored
        if (previous == null || items == null) return@SideEffect

        val firstItem = items.firstOrNull()
        if (firstItem?.key == previous.firstOrNull()?.key) return@SideEffect

        if (!gridState.canScrollBackward) gridState.requestScrollToItem(0)
        if (firstItem is Item.SortItem) onSortRowShown()
    }
}

/**
 * The grouped list of scenarios, with its sort row and its fast scroller. Shared by the launcher screen and the overlay
 * scenario picker, that display different rows.
 *
 * @param contentPadding the padding of the container (bars, insets).
 * @param bottomPadding the space below the last item.
 * @param scenarioRow displays a scenario at its [ScenarioRowPosition], with the given modifier.
 */
@Composable
internal fun ScenarioGrid(
    items: List<Item>,
    gridState: LazyStaggeredGridState,
    fastScrollerState: FastScrollerState,
    contentPadding: PaddingValues,
    bottomPadding: Dp,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    scenarioRow: @Composable (item: Item.ScenarioItem, position: ScenarioRowPosition, modifier: Modifier) -> Unit,
) {
    // The touch target of the chips is taller than them
    val listTopPadding = if (items.firstOrNull() is Item.SortItem) KlickrTheme.spacing.xs else KlickrTheme.spacing.s

    val layoutDirection = LocalLayoutDirection.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
            )
    ) {
        val columnCount = getColumnCount(maxWidth - KlickrTheme.spacing.l * 2)
        val firstScenarioIndex = items.indexOfFirst { item -> item is Item.ScenarioItem }
        val firstRows = getFirstRows(firstScenarioIndex, columnCount)
        val lastRows by rememberLastRows(gridState, firstScenarioIndex, items.lastIndex, columnCount)

        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(columnCount),
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = PaddingValues(
                start = KlickrTheme.spacing.l,
                end = KlickrTheme.spacing.l,
                top = contentPadding.calculateTopPadding() + listTopPadding,
                bottom = contentPadding.calculateBottomPadding() + bottomPadding,
            ),
            verticalItemSpacing = RowSpacing,
            horizontalArrangement = Arrangement.spacedBy(ColumnSpacing),
        ) {
            itemsIndexed(
                items = items,
                key = { _, item -> item.key },
                contentType = { _, item -> item::class },
                span = { _, item ->
                    if (item is Item.ScenarioItem) StaggeredGridItemSpan.SingleLane
                    else StaggeredGridItemSpan.FullLine
                },
            ) { index, item ->
                val itemModifier = Modifier.fillMaxWidth().animateItem()

                when (item) {
                    is Item.SortItem -> ScenarioSortHeader(
                        item = item,
                        onSortTypeClick = onSortTypeClick,
                        onSmartChipClick = onSmartChipClick,
                        onDumbChipClick = onDumbChipClick,
                        onSortOrderClick = onSortOrderClick,
                        modifier = itemModifier,
                    )

                    is Item.ScenarioItem -> scenarioRow(
                        item,
                        ScenarioRowPosition(isFirst = index in firstRows, isLast = index in lastRows),
                        itemModifier,
                    )
                }
            }
        }

        FastScroller(
            state = fastScrollerState,
            label = { index -> scenarioSectionLabel(items, index.coerceAtLeast(firstScenarioIndex)) },
            modifier = Modifier.padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
        )
    }
}

/** @return the section of the scenario at [index], null if the list isn't sorted. */
@Composable
private fun scenarioSectionLabel(items: List<Item>, index: Int): String? {
    val sortItem = items.firstOrNull() as? Item.SortItem ?: return null
    val scenarioItem = items.getOrNull(index) as? Item.ScenarioItem ?: return null
    val locale = LocalConfiguration.current.locales[0]

    return scenarioSectionText(
        getScenarioSection(
            sortType = sortItem.sortType,
            item = scenarioItem,
            now = System.currentTimeMillis(),
            timeZone = TimeZone.getDefault(),
            locale = locale,
        )
    )
}

@Composable
private fun rememberLastRows(
    gridState: LazyStaggeredGridState,
    firstScenarioIndex: Int,
    lastIndex: Int,
    columnCount: Int,
): State<Set<Int>> =
    remember(gridState, firstScenarioIndex, lastIndex, columnCount) {
        derivedStateOf {
            getLastRows(
                visibleCells = gridState.layoutInfo.visibleItemsInfo.map { GridCell(index = it.index, lane = it.lane) },
                firstScenarioIndex = firstScenarioIndex,
                lastIndex = lastIndex,
                columnCount = columnCount,
            )
        }
    }

/** Same result as [StaggeredGridCells.Adaptive], but the position of the rows depends on it. */
private fun getColumnCount(availableWidth: Dp): Int =
    ((availableWidth + ColumnSpacing) / (ColumnMinWidth + ColumnSpacing)).toInt().coerceAtLeast(1)

private val ColumnMinWidth = 360.dp
private val ColumnSpacing = 12.dp
private val RowSpacing = 3.dp

@ComponentPreviews
@Composable
private fun ScenarioGridPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            val gridState = rememberLazyStaggeredGridState()
            ScenarioGrid(
                items = listOf(
                    previewSortItem(),
                    previewSmartScenarioItem(id = 1, tileSlot = 1),
                    previewDumbScenarioItem(id = 2),
                    previewSmartScenarioItem(id = 3, name = "Auto-collect farm"),
                ),
                gridState = gridState,
                fastScrollerState = rememberFastScrollerState(gridState),
                contentPadding = PaddingValues(),
                bottomPadding = KlickrTheme.spacing.l,
                onSortTypeClick = {},
                onSmartChipClick = {},
                onDumbChipClick = {},
                onSortOrderClick = {},
            ) { item, position, itemModifier ->
                ScenarioRow(
                    item = item,
                    position = position,
                    onStartClick = {},
                    onExpandCollapseClick = {},
                    onRenameClick = {},
                    onCopyClick = {},
                    onTileClick = {},
                    onDeleteClick = {},
                    modifier = itemModifier,
                )
            }
        }
    }
}
