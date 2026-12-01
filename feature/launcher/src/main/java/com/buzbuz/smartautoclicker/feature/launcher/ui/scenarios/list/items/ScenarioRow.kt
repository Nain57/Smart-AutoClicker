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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.colors.selectedRowContainer
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

/**
 * Row of a scenario in the grouped list, with its details when expanded.
 *
 * Only its header starts the scenario.
 *
 * @param position the position of the row in its column.
 */
@Composable
internal fun ScenarioRow(
    item: ScenarioItem,
    position: ScenarioRowPosition,
    onStartClick: () -> Unit,
    onExpandCollapseClick: () -> Unit,
    onRenameClick: () -> Unit,
    onCopyClick: () -> Unit,
    onTileClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowColor by animateColorAsState(
        when {
            item.highlighted -> MaterialTheme.colorScheme.selectedRowContainer
            item.expanded -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainer
        }
    )

    Surface(
        modifier = modifier,
        shape = scenarioRowShape(position),
        color = rowColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column {
            ScenarioRowHeader(
                item = item,
                rowColor = rowColor,
                onClick = onStartClick,
                onClickLabel = stringResource(R.string.content_desc_start_scenario, item.displayName),
            ) {
                ExpandCollapseButton(expanded = item.expanded, onClick = onExpandCollapseClick)
            }

            AnimatedVisibility(visible = item.expanded) {
                ScenarioDetails(
                    item = item,
                    onRenameClick = onRenameClick,
                    onCopyClick = onCopyClick,
                    onTileClick = onTileClick,
                    onDeleteClick = onDeleteClick,
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun ScenarioRowPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val items = listOf(
                    previewSmartScenarioItem(id = 1, tileSlot = 1, expanded = true),
                    previewDumbScenarioItem(id = 2, highlighted = true),
                    previewDumbScenarioItem(id = 3, expanded = true),
                    previewEmptySmartScenarioItem(id = 4, expanded = true),
                )
                items.forEachIndexed { index, item ->
                    ScenarioRow(
                        item = item,
                        position = ScenarioRowPosition(isFirst = index == 0, isLast = index == items.lastIndex),
                        onStartClick = {},
                        onExpandCollapseClick = {},
                        onRenameClick = {},
                        onCopyClick = {},
                        onTileClick = {},
                        onDeleteClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
