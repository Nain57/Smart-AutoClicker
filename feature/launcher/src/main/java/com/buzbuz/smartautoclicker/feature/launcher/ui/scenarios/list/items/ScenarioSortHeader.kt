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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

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
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        FlowRow(
            modifier = Modifier.padding(end = KlickrTheme.spacing.s),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            ScenarioTypeChip(
                text = stringResource(R.string.item_title_smart_scenario),
                selected = item.smartVisible,
                onClick = { onSmartChipClick(!item.smartVisible) },
            )
            ScenarioTypeChip(
                text = stringResource(R.string.item_title_dumb_scenario),
                selected = item.dumbVisible,
                onClick = { onDumbChipClick(!item.dumbVisible) },
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SortTypeChip(
                sortType = item.sortType,
                onSortTypeClick = onSortTypeClick,
                modifier = Modifier.weight(1f, fill = false),
            )
            SortOrderButton(
                isReversed = item.changeOrderChecked,
                onClick = { onSortOrderClick(!item.changeOrderChecked) },
            )
        }
    }
}

@Composable
private fun ScenarioTypeChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val selectedIcon = @Composable {
        Icon(
            painter = painterResource(R.drawable.ds_ic_confirm),
            contentDescription = null,
            modifier = Modifier.size(FilterChipDefaults.IconSize),
        )
    }

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { ChipLabel(text) },
        leadingIcon = if (selected) selectedIcon else null,
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

/** Displays the current sort type, and opens a menu to change it. */
@Composable
private fun SortTypeChip(
    sortType: ScenarioSortType,
    onSortTypeClick: (ScenarioSortType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMenuShown by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        AssistChip(
            onClick = { isMenuShown = true },
            label = { ChipLabel(stringResource(sortType.titleRes)) },
            modifier = Modifier.semantics { role = Role.DropdownList },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_sort),
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                leadingIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            border = AssistChipDefaults.assistChipBorder(
                enabled = true,
                borderColor = MaterialTheme.colorScheme.outline,
            ),
        )

        DropdownMenu(expanded = isMenuShown, onDismissRequest = { isMenuShown = false }) {
            ScenarioSortType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(stringResource(type.titleRes)) },
                    onClick = {
                        isMenuShown = false
                        onSortTypeClick(type)
                    },
                    leadingIcon = { Icon(painter = painterResource(type.iconRes), contentDescription = null) },
                    trailingIcon = {
                        if (type == sortType) {
                            Icon(painter = painterResource(R.drawable.ds_ic_confirm), contentDescription = null)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SortOrderButton(isReversed: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .size(width = OrderButtonWidth, height = KlickrTheme.dimensions.minTouchTarget),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = OrderButtonWidth, height = OrderButtonHeight)
                .clip(OrderButtonShape)
                .background(if (isReversed) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                .border(OrderButtonBorder, MaterialTheme.colorScheme.outline, OrderButtonShape)
                .indication(interactionSource, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(
                    if (isReversed) R.drawable.ic_arrow_upward else R.drawable.ic_arrow_downward
                ),
                contentDescription = stringResource(
                    if (isReversed) R.string.content_desc_sort_order_reversed
                    else R.string.content_desc_sort_order_default
                ),
                modifier = Modifier.size(OrderButtonIconSize),
                tint =
                    if (isReversed) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ChipLabel(text: String) {
    Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

private val OrderButtonWidth = 40.dp
private val OrderButtonHeight = 32.dp
private val OrderButtonIconSize = 18.dp
private val OrderButtonBorder = 1.dp
private val OrderButtonShape = RoundedCornerShape(8.dp)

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
