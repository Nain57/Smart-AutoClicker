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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.CheckableIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtons
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState

/** Header of the scenario list, sorting and filtering its scenarios. */
@Composable
internal fun ScenarioSortHeader(
    item: ScenarioListUiState.Item.SortItem,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    onSmartChipClick: (Boolean) -> Unit,
    onDumbChipClick: (Boolean) -> Unit,
    onSortOrderClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sortTypes = ScenarioSortType.entries

    Column(
        modifier = modifier.padding(vertical = KlickrTheme.spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SegmentedButtons(
            items = sortTypes.map { type ->
                SegmentedButtonItem(text = stringResource(type.titleRes), icon = type.iconRes)
            },
            selectedIndex = sortTypes.indexOf(item.sortType),
            onSelectionChange = { index -> index?.let { onSortTypeClick(sortTypes[it]) } },
        )

        Row(
            modifier = Modifier.padding(top = KlickrTheme.spacing.s),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScenarioTypeChip(
                text = stringResource(R.string.item_title_smart_scenario),
                icon = R.drawable.ic_smart,
                selected = item.smartVisible,
                onClick = { onSmartChipClick(!item.smartVisible) },
            )
            ScenarioTypeChip(
                text = stringResource(R.string.item_title_dumb_scenario),
                icon = R.drawable.ic_dumb,
                selected = item.dumbVisible,
                onClick = { onDumbChipClick(!item.dumbVisible) },
            )

            Spacer(Modifier.width(KlickrTheme.spacing.l))

            CheckableIconButton(
                icon = R.drawable.ic_sort_order,
                contentDescription = null,
                checked = item.changeOrderChecked,
                onCheckedChange = onSortOrderClick,
            )
        }
    }
}

@Composable
private fun ScenarioTypeChip(
    text: String,
    @DrawableRes icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
        leadingIcon = {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(FilterChipDefaults.IconSize),
            )
        },
    )
}

private val ScenarioSortType.titleRes: Int
    get() = when (this) {
        ScenarioSortType.NAME -> R.string.item_scenario_filter_by_name
        ScenarioSortType.RECENT -> R.string.item_scenario_filter_by_recent
        ScenarioSortType.MOST_USED -> R.string.item_scenario_filter_by_most_used
    }

private val ScenarioSortType.iconRes: Int
    get() = when (this) {
        ScenarioSortType.NAME -> R.drawable.ic_sort_name
        ScenarioSortType.RECENT -> R.drawable.ic_sort_recent
        ScenarioSortType.MOST_USED -> R.drawable.ic_most_used
    }

@ComponentPreviews
@Composable
private fun ScenarioSortHeaderPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ScenarioSortHeader(
                item = previewSortItem(),
                onSortTypeClick = {},
                onSmartChipClick = {},
                onDumbChipClick = {},
                onSortOrderClick = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
