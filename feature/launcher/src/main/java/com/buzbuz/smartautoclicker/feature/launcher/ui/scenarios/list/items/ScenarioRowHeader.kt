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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.lastUsedText
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.runCountText
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.scenarioSummaryText
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

/**
 * Always visible part of a scenario: `[type icon] name, summary and statistics [expand/collapse]`.
 *
 * Clicking on it starts the scenario, or toggles its checkbox when the user is selecting the scenarios to backup.
 *
 * @param rowColor the color behind the header.
 */
@Composable
internal fun ScenarioRowHeader(
    item: ScenarioItem,
    rowColor: Color,
    onStartClick: () -> Unit,
    onExpandCollapseClick: () -> Unit,
    onBackupSelectionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backupSelection = item.backupSelection
    val clickModifier =
        if (backupSelection != null) Modifier.toggleable(
            value = backupSelection,
            role = Role.Checkbox,
            onValueChange = { onBackupSelectionClick() },
        )
        else Modifier.clickable(
            onClickLabel = stringResource(R.string.content_desc_start_scenario, item.displayName),
            role = Role.Button,
            onClick = onStartClick,
        )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(clickModifier)
            .heightIn(min = HeaderMinHeight)
            .padding(
                start = KlickrTheme.spacing.l,
                end = KlickrTheme.spacing.s,
                top = KlickrTheme.spacing.s,
                bottom = KlickrTheme.spacing.s,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScenarioTypeIcon(
            item = item,
            rowColor = rowColor,
            showTileBadge = item.isTileScenario && backupSelection == null,
        )
        Spacer(Modifier.width(14.dp))
        ScenarioTexts(item = item, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(KlickrTheme.spacing.s))

        if (backupSelection != null) {
            Box(
                modifier = Modifier.size(KlickrTheme.dimensions.minTouchTarget),
                contentAlignment = Alignment.Center,
            ) {
                Checkbox(checked = backupSelection, onCheckedChange = null)
            }
        } else {
            ExpandCollapseButton(expanded = item.expanded, onClick = onExpandCollapseClick)
        }
    }
}

@Composable
private fun ScenarioTexts(item: ScenarioItem, modifier: Modifier = Modifier) {
    // The surface colors can be unreadable on a selected row with a high contrast dynamic theme
    val colors = MaterialTheme.colorScheme
    val isSelected = item.backupSelection == true
    val nameColor = if (isSelected) colors.onSecondaryContainer else colors.onSurface
    val detailsColor = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        SingleLineText(
            text = item.displayName,
            style = MaterialTheme.typography.titleMedium,
            color = nameColor,
        )
        SingleLineText(
            text = scenarioSummaryText(item),
            style = MaterialTheme.typography.bodyMedium,
            color = detailsColor,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatIcon(R.drawable.ic_schedule, detailsColor)
            SingleLineText(
                text = lastUsedText(item.lastStartTimestamp),
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodySmall,
                color = detailsColor,
            )

            if (item.lastStartTimestamp != 0L) {
                SingleLineText(
                    text = "·",
                    modifier = Modifier
                        .padding(horizontal = KlickrTheme.spacing.xxs)
                        .clearAndSetSemantics {},
                    style = MaterialTheme.typography.bodySmall,
                    color = detailsColor,
                )
                StatIcon(R.drawable.ic_trending_up, detailsColor)
                SingleLineText(
                    text = runCountText(item.startCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = detailsColor,
                )
            }
        }
    }
}

@Composable
private fun SingleLineText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun StatIcon(@DrawableRes icon: Int, color: Color) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(StatIconSize),
        tint = color,
    )
}

@Composable
private fun ExpandCollapseButton(expanded: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(KlickrTheme.dimensions.minTouchTarget)
            .semantics {
                val toggle = {
                    onClick()
                    true
                }
                if (expanded) collapse(action = toggle) else expand(action = toggle)
            },
    ) {
        Icon(
            painter = painterResource(if (expanded) R.drawable.ds_ic_chevron_up else R.drawable.ds_ic_chevron_down),
            contentDescription = stringResource(
                if (expanded) R.string.content_desc_hide_scenario_details
                else R.string.content_desc_show_scenario_details
            ),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val HeaderMinHeight = 80.dp
private val StatIconSize = 14.dp

@ComponentPreviews
@Composable
private fun ScenarioRowHeaderPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column {
                val items = listOf(
                    previewSmartScenarioItem(id = 1, isTileScenario = true, expanded = true),
                    previewDumbScenarioItem(id = 2),
                    previewEmptySmartScenarioItem(id = 3),
                    previewEmptyDumbScenarioItem(id = 4),
                    previewSmartScenarioItem(id = 5, isTileScenario = true, backupSelection = true),
                    previewDumbScenarioItem(id = 6, backupSelection = false),
                )
                items.forEach { item ->
                    ScenarioRowHeader(
                        item = item,
                        rowColor = MaterialTheme.colorScheme.surfaceContainer,
                        onStartClick = {},
                        onExpandCollapseClick = {},
                        onBackupSelectionClick = {},
                    )
                }
            }
        }
    }
}
