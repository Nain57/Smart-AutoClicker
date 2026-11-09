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

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.timeSinceText

import java.util.Locale

/** [ScenarioCard] of a smart scenario, with its events in its details. */
@Composable
internal fun SmartScenarioCard(
    item: ScenarioListUiState.Item.ScenarioItem.Valid.Smart,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onStartClick: () -> Unit,
    onExpandCollapseClick: () -> Unit,
    onExportClick: () -> Unit,
    onCopyClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScenarioCard(
        typeIcon = R.drawable.ic_smart,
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

        Row {
            ScenarioStat(
                icon = R.drawable.ic_detection_quality,
                text = String.format(Locale.getDefault(), "%d", item.detectionQuality),
                modifier = Modifier.width(ScenarioStatFirstColumnWidth),
            )
            ScenarioStat(
                icon = R.drawable.ic_trigger_event,
                text = String.format(Locale.getDefault(), "%d", item.triggerEventCount),
            )
        }

        if (item.eventsItems.isEmpty()) {
            Text(
                text = stringResource(R.string.message_empty_image_events_scenario_list),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = KlickrTheme.spacing.s),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs)) {
                items(items = item.eventsItems, key = { event -> event.id }) { event ->
                    ScenarioEventCard(item = event, bitmapProvider = bitmapProvider)
                }
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun SmartScenarioCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                SmartScenarioCard(
                    item = previewSmartScenarioItem(id = 1, name = "My cool scenario", expanded = true),
                    bitmapProvider = { null },
                    onStartClick = {},
                    onExpandCollapseClick = {},
                    onExportClick = {},
                    onCopyClick = {},
                    onDeleteClick = {},
                    modifier = Modifier.fillMaxWidth(),
                )
                SmartScenarioCard(
                    item = previewSmartScenarioItem(id = 2, name = "Collapsed scenario"),
                    bitmapProvider = { null },
                    onStartClick = {},
                    onExpandCollapseClick = {},
                    onExportClick = {},
                    onCopyClick = {},
                    onDeleteClick = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
