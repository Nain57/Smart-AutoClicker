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
package com.buzbuz.smartautoclicker.feature.backup.ui.export

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioTypeAvatar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.dumbScenarioSummaryText
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.smartScenarioSummaryText
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.backup.domain.ExportableScenario

/**
 * A scenario that can be selected for the export: `[type avatar] name and summary [checkbox]`.
 * The whole row toggles the selection.
 *
 * @param isFirst true for the first row of the list, its top corners are rounded.
 * @param isLast true for the last row of the list, its bottom corners are rounded.
 */
@Composable
internal fun ExportScenarioRow(
    item: ExportItem,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val rowColor by animateColorAsState(if (item.isSelected) colors.primaryContainer else colors.surfaceContainer)
    val nameColor = if (item.isSelected) colors.onPrimaryContainer else colors.onSurface
    val summaryColor = if (item.isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = rowShape(isFirst, isLast),
        color = rowColor,
    ) {
        Row(
            modifier = Modifier
                .toggleable(value = item.isSelected, role = Role.Checkbox, onValueChange = { onClick() })
                .heightIn(min = RowMinHeight)
                .padding(start = KlickrTheme.spacing.l, end = KlickrTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            ScenarioTypeAvatar(isSmart = item.scenario is ExportableScenario.Smart, isEmpty = false)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = KlickrTheme.spacing.m),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.scenario.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = scenarioSummaryText(item.scenario),
                    style = MaterialTheme.typography.bodySmall,
                    color = summaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Checkbox(
                checked = item.isSelected,
                onCheckedChange = null,
                modifier = Modifier.padding(KlickrTheme.spacing.m),
            )
        }
    }
}

@Composable
private fun scenarioSummaryText(scenario: ExportableScenario): String =
    when (scenario) {
        is ExportableScenario.Smart -> smartScenarioSummaryText(scenario.eventCount, scenario.groupCount)
        is ExportableScenario.Dumb -> dumbScenarioSummaryText(scenario.actionCount, scenario.repeatCount)
    }

private fun rowShape(isFirst: Boolean, isLast: Boolean): Shape =
    RoundedCornerShape(
        topStart = if (isFirst) OuterCornerRadius else InnerCornerRadius,
        topEnd = if (isFirst) OuterCornerRadius else InnerCornerRadius,
        bottomStart = if (isLast) OuterCornerRadius else InnerCornerRadius,
        bottomEnd = if (isLast) OuterCornerRadius else InnerCornerRadius,
    )

private val RowMinHeight = 72.dp
private val OuterCornerRadius = 20.dp
private val InnerCornerRadius = 4.dp

@ComponentPreviews
@Composable
private fun ExportScenarioRowPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val items = listOf(
                    previewSmartExportItem(id = 1, name = "Auto quest", isSelected = true),
                    previewDumbExportItem(id = 2, name = "Close ads", isSelected = false),
                    previewDumbExportItem(id = 3, name = "A very long scenario name to ellipsize", isSelected = true),
                )
                items.forEachIndexed { index, item ->
                    ExportScenarioRow(
                        item = item,
                        isFirst = index == 0,
                        isLast = index == items.lastIndex,
                        onClick = {},
                    )
                }
            }
        }
    }
}

internal fun previewSmartExportItem(id: Long, name: String, isSelected: Boolean): ExportItem =
    ExportItem(
        scenario = ExportableScenario.Smart(
            key = ScenarioKey(ScenarioKey.Type.SMART, id),
            name = name,
            lastStartTimestamp = 0,
            startCount = 0,
            eventCount = 4,
            groupCount = 2,
        ),
        isSelected = isSelected,
    )

internal fun previewDumbExportItem(id: Long, name: String, isSelected: Boolean): ExportItem =
    ExportItem(
        scenario = ExportableScenario.Dumb(
            key = ScenarioKey(ScenarioKey.Type.DUMB, id),
            name = name,
            lastStartTimestamp = 0,
            startCount = 0,
            actionCount = 3,
            repeatCount = 1,
        ),
        isSelected = isSelected,
    )
