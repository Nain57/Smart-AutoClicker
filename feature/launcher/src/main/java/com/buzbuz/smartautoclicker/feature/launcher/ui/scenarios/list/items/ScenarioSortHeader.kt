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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioFilterSortRow
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState

/** Header of the scenario list, filtering and sorting its scenarios: `[smart] [dumb]     [sort type] [order]`. */
@Composable
internal fun ScenarioSortHeader(
    item: ScenarioListUiState.Item.SortItem,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScenarioFilterSortRow(
        smartVisible = item.smartVisible,
        dumbVisible = item.dumbVisible,
        sortOptions = ScenarioSortType.entries,
        selectedSort = item.sortType,
        sortTitle = { type -> stringResource(type.titleRes) },
        sortIcon = { type -> type.iconRes },
        isReversed = item.changeOrderChecked,
        onSmartVisibleChange = onSmartChipClick,
        onDumbVisibleChange = onDumbChipClick,
        onSortClick = onSortTypeClick,
        onReversedChange = onSortOrderClick,
        modifier = modifier,
    )
}

private val ScenarioSortType.titleRes: Int
    get() = when (this) {
        ScenarioSortType.NAME -> R.string.ds_scenario_sort_by_name
        ScenarioSortType.RECENT -> R.string.ds_scenario_sort_by_recent
        ScenarioSortType.MOST_USED -> R.string.ds_scenario_sort_by_most_used
    }

private val ScenarioSortType.iconRes: Int
    get() = when (this) {
        ScenarioSortType.NAME -> R.drawable.ds_ic_sort_name
        ScenarioSortType.RECENT -> R.drawable.ds_ic_sort_recent
        ScenarioSortType.MOST_USED -> R.drawable.ds_ic_most_used
    }

@ComponentPreviews
@Composable
private fun ScenarioSortHeaderPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l)) {
                val items = listOf(
                    previewSortItem(),
                    previewSortItem(sortType = ScenarioSortType.MOST_USED, dumbVisible = false, isReversed = true),
                )
                items.forEach { item ->
                    ScenarioSortHeader(
                        item = item,
                        onSortTypeClick = {},
                        onSmartChipClick = {},
                        onDumbChipClick = {},
                        onSortOrderClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
