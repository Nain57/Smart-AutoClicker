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
package com.buzbuz.smartautoclicker.feature.launcher.ui.overlay.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.colors.selectedRowContainer
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioRowHeader
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.ScenarioRowPosition
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewDumbScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.previewSmartScenarioItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items.scenarioRowShape
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

/**
 * Row of a scenario in the overlay scenario picker: the header of the launcher row, without details.
 * The current scenario is highlighted, with a check mark.
 *
 * @param position the position of the row in its column.
 */
@Composable
internal fun ScenarioPickRow(
    item: ScenarioItem,
    position: ScenarioRowPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowColor =
        if (item.highlighted) MaterialTheme.colorScheme.selectedRowContainer
        else MaterialTheme.colorScheme.surfaceContainer

    Surface(
        modifier = modifier.semantics { selected = item.highlighted },
        shape = scenarioRowShape(position),
        color = rowColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        ScenarioRowHeader(
            item = item,
            rowColor = rowColor,
            onClick = onClick,
            onClickLabel = stringResource(R.string.content_desc_pick_scenario, item.displayName),
        ) {
            if (item.highlighted) {
                Icon(
                    painter = painterResource(R.drawable.ds_ic_confirm),
                    contentDescription = stringResource(R.string.content_desc_current_scenario),
                    modifier = Modifier
                        .size(KlickrTheme.dimensions.minTouchTarget)
                        .wrapContentSize(),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun ScenarioPickRowPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val items = listOf(
                    previewSmartScenarioItem(id = 1, tileSlot = 1, highlighted = true),
                    previewDumbScenarioItem(id = 2),
                    previewSmartScenarioItem(id = 3, name = "Auto-collect farm", lastStart = null, startCount = 0),
                )
                items.forEachIndexed { index, item ->
                    ScenarioPickRow(
                        item = item,
                        position = ScenarioRowPosition(isFirst = index == 0, isLast = index == items.lastIndex),
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
