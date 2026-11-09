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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.overview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.DataDisplayField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R

/**
 * The global statistics of the last debug report.
 *
 * @param onReportNotAvailable called when the report or its scenario can't be found anymore.
 */
@Composable
internal fun DebugReportOverviewPage(
    onReportNotAvailable: () -> Unit,
    viewModel: DebugReportOverviewViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        if (uiState is DebugReportOverviewUiState.NotAvailable) onReportNotAvailable()
    }

    DebugReportOverview(uiState = uiState)
}

@Composable
internal fun DebugReportOverview(
    uiState: DebugReportOverviewUiState,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        DebugReportOverviewUiState.Loading -> Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        DebugReportOverviewUiState.NotAvailable -> Unit

        is DebugReportOverviewUiState.Available -> Box(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
        ) {
            ContentCard(modifier = Modifier.fillMaxWidth()) {
                val entries = uiState.entries()
                entries.forEachIndexed { index, entry ->
                    DataDisplayField(
                        title = stringResource(entry.titleRes),
                        description = FieldDescription.Single(entry.value),
                    )
                    if (index < entries.lastIndex) HorizontalFieldDivider()
                }
            }
        }
    }
}

private fun DebugReportOverviewUiState.Available.entries(): List<OverviewEntry> =
    listOf(
        scenario,
        totalDuration,
        frameCount,
        averageFrameProcessingDuration,
        imageEventFulfilledCount,
        triggerEventFulfilledCount,
    )

@ScreenPreviews
@Composable
private fun DebugReportOverviewPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            DebugReportOverview(
                uiState = DebugReportOverviewUiState.Available(
                    scenario = OverviewEntry(R.string.input_field_label_scenario_name, "My scenario"),
                    totalDuration = OverviewEntry(R.string.item_title_report_total_duration, "1m 25s"),
                    frameCount = OverviewEntry(R.string.item_title_report_frame_processed, "1254"),
                    averageFrameProcessingDuration =
                        OverviewEntry(R.string.item_title_report_avg_image_processing_duration, "42ms"),
                    imageEventFulfilledCount = OverviewEntry(R.string.item_title_report_image_event_fulfilled, "12"),
                    triggerEventFulfilledCount =
                        OverviewEntry(R.string.item_title_report_trigger_event_fulfilled, "3"),
                ),
            )
        }
    }
}
