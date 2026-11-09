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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.timeSinceText

import java.util.Locale

/** [ScenarioCard] of a dumb scenario, with the count of each action type and its limits in its details. */
@Composable
internal fun DumbScenarioCard(
    item: ScenarioListUiState.Item.ScenarioItem.Valid.Dumb,
    onStartClick: () -> Unit,
    onExpandCollapseClick: () -> Unit,
    onExportClick: () -> Unit,
    onCopyClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScenarioCard(
        typeIcon = R.drawable.ic_dumb,
        name = item.displayName,
        expanded = item.expanded,
        showExportCheckbox = item.showExportCheckbox,
        checkedForExport = item.checkedForExport,
        onStartClick = onStartClick,
        onExpandCollapseClick = onExpandCollapseClick,
        onExportClick = onExportClick,
        onCopyClick = onCopyClick,
        onDeleteClick = onDeleteClick,
        modifier = modifier,
    ) {
        Row {
            ScenarioStat(
                icon = R.drawable.ic_most_used,
                text = String.format(Locale.getDefault(), "%d", item.startCount),
                modifier = Modifier.width(ScenarioStatFirstColumnWidth),
            )
            ScenarioStat(icon = R.drawable.ic_sort_recent, text = timeSinceText(item.lastStartTimestamp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
            ScenarioStat(
                icon = R.drawable.ic_click_small,
                text = String.format(Locale.getDefault(), "%d", item.clickCount),
            )
            ScenarioStat(
                icon = R.drawable.ic_swipe_small,
                text = String.format(Locale.getDefault(), "%d", item.gestureCount),
            )
            ScenarioStat(
                icon = R.drawable.ic_wait_small,
                text = String.format(Locale.getDefault(), "%d", item.pauseCount),
            )
        }

        Column {
            Text(text = item.repeatText, style = MaterialTheme.typography.bodyLarge)
            Text(text = item.maxDurationText, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@ComponentPreviews
@Composable
private fun DumbScenarioCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            DumbScenarioCard(
                item = previewDumbScenarioItem(id = 1, name = "My simple scenario", expanded = true),
                onStartClick = {},
                onExpandCollapseClick = {},
                onExportClick = {},
                onCopyClick = {},
                onDeleteClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(KlickrTheme.spacing.l),
            )
        }
    }
}
