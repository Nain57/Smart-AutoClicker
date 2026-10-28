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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.smart.debugging.R
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.events.FilteredEventsSelectorDestination

import kotlin.math.roundToLong

/**
 * Selects the filters applied to the debug report timeline.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param reportDurationMs the duration of the debug report, the upper bound of the time filter.
 * @param currentFilters the filters applied to the timeline when the dialog is opened.
 * @param onFiltersApplied called with the selected filters when they are saved, before closing the dialog.
 */
internal class DebugReportTimelineFiltersDestination(
    val reportDurationMs: Long,
    val currentFilters: List<DebugReportTimelineFilter>,
    val onFiltersApplied: (List<DebugReportTimelineFilter>) -> Unit,
) : DialogDestination

@Composable
internal fun DebugReportTimelineFiltersScreen(
    backStack: OverlayBackStack,
    destination: DebugReportTimelineFiltersDestination,
    viewModel: DebugReportTimelineFiltersViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }
    val onEventsSelectorClicked: (DebugReportTimelineFilter.Events) -> Unit = { filter ->
        backStack.push(
            destination = FilteredEventsSelectorDestination(
                eventsFilter = filter,
                onFilterSelected = viewModel::setEventsFilter,
            ),
            displayOverCurrent = true,
        )
    }

    BackHandler(onBack = close)

    DebugReportTimelineFiltersDialog(
        uiState = uiState,
        onSaveClicked = dropUnlessResumed {
            destination.onFiltersApplied(viewModel.getFilters())
            close()
        },
        onDismissClicked = dropUnlessResumed(block = close),
        onTimeRangeChanged = viewModel::setTimeRange,
        onShowImageEventsChanged = viewModel::setShowImageEvents,
        onSelectImageEventsClicked = dropUnlessResumed { onEventsSelectorClicked(viewModel.getImageEventsFilter()) },
        onShowTriggerEventsChanged = viewModel::setShowTriggerEvents,
        onSelectTriggerEventsClicked = dropUnlessResumed {
            onEventsSelectorClicked(viewModel.getTriggerEventsFilter())
        },
        onShowHoldChecksChanged = viewModel::setShowHoldChecks,
        onShowReleasesChanged = viewModel::setShowReleases,
    )
}

@Composable
internal fun DebugReportTimelineFiltersDialog(
    uiState: DebugReportTimelineFiltersUiState,
    onSaveClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onTimeRangeChanged: (lowerValueMs: Long, upperValueMs: Long) -> Unit,
    onShowImageEventsChanged: (Boolean) -> Unit,
    onSelectImageEventsClicked: () -> Unit,
    onShowTriggerEventsChanged: (Boolean) -> Unit,
    onSelectTriggerEventsClicked: () -> Unit,
    onShowHoldChecksChanged: (Boolean) -> Unit,
    onShowReleasesChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_overlay_title_timeline_filters),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            TimeFilterCard(
                uiState = uiState.time,
                onTimeRangeChanged = onTimeRangeChanged,
                modifier = Modifier.fillMaxWidth(),
            )

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                EventsFilterFields(
                    uiState = uiState.imageEvents,
                    title = stringResource(R.string.field_debug_filter_image_events_title),
                    showDescriptionOn = stringResource(R.string.field_debug_filter_image_events_show_desc_on),
                    showDescriptionOff = stringResource(R.string.field_debug_filter_image_events_show_desc_off),
                    onShowChanged = onShowImageEventsChanged,
                    onSelectClicked = onSelectImageEventsClicked,
                )
                HorizontalFieldDivider()
                EventsFilterFields(
                    uiState = uiState.triggerEvents,
                    title = stringResource(R.string.field_debug_filter_trigger_events_title),
                    showDescriptionOn = stringResource(R.string.field_debug_filter_trigger_events_show_desc_on),
                    showDescriptionOff = stringResource(R.string.field_debug_filter_trigger_events_show_desc_off),
                    onShowChanged = onShowTriggerEventsChanged,
                    onSelectClicked = onSelectTriggerEventsClicked,
                )
            }

            uiState.hold?.let { holdUiState ->
                ContentCard(modifier = Modifier.fillMaxWidth()) {
                    SwitchField(
                        title = stringResource(R.string.field_debug_filter_hold_checks_title),
                        checked = holdUiState.showHoldChecks,
                        onCheckedChange = onShowHoldChecksChanged,
                        description = showDescription(
                            isShown = holdUiState.showHoldChecks,
                            on = stringResource(R.string.field_debug_filter_hold_checks_show_desc_on),
                            off = stringResource(R.string.field_debug_filter_hold_checks_show_desc_off),
                        ),
                    )
                    HorizontalFieldDivider()
                    SwitchField(
                        title = stringResource(R.string.field_debug_filter_releases_title),
                        checked = holdUiState.showReleases,
                        onCheckedChange = onShowReleasesChanged,
                        description = showDescription(
                            isShown = holdUiState.showReleases,
                            on = stringResource(R.string.field_debug_filter_releases_show_desc_on),
                            off = stringResource(R.string.field_debug_filter_releases_show_desc_off),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeFilterCard(
    uiState: DebugReportTimeFilterUiState,
    onTimeRangeChanged: (lowerValueMs: Long, upperValueMs: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(text = uiState.lowerValueText, style = MaterialTheme.typography.bodyLarge)
            Text(text = uiState.upperValueText, style = MaterialTheme.typography.bodyLarge)
        }

        if (uiState.isRangeSelectable) {
            RangeSlider(
                value = uiState.lowerValueMs.toFloat()..uiState.upperValueMs.toFloat(),
                onValueChange = { range ->
                    onTimeRangeChanged(range.start.roundToLong(), range.endInclusive.roundToLong())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = KlickrTheme.spacing.s),
                valueRange = 0f..uiState.durationMs.toFloat(),
            )
        }
    }
}

@Composable
private fun EventsFilterFields(
    uiState: DebugReportEventsFilterUiState,
    title: String,
    showDescriptionOn: String,
    showDescriptionOff: String,
    onShowChanged: (Boolean) -> Unit,
    onSelectClicked: () -> Unit,
) {
    SwitchField(
        title = title,
        checked = uiState.isShown,
        onCheckedChange = onShowChanged,
        description = showDescription(isShown = uiState.isShown, on = showDescriptionOn, off = showDescriptionOff),
    )
    HorizontalFieldDivider()
    SelectorField(
        title = stringResource(R.string.field_debug_filter_events_show_title),
        onClick = onSelectClicked,
        enabled = uiState.isShown,
        description = FieldDescription.Single(
            if (uiState.filteredCount == 0) stringResource(R.string.field_debug_filter_events_show_select_desc_none)
            else stringResource(R.string.field_debug_filter_events_show_select_desc, uiState.filteredCount)
        ),
    )
}

private fun showDescription(isShown: Boolean, on: String, off: String): FieldDescription =
    FieldDescription.Stable(texts = listOf(on, off), selectedIndex = if (isShown) 0 else 1)

@ScreenPreviews
@Composable
private fun DebugReportTimelineFiltersDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        DebugReportTimelineFiltersDialog(
            uiState = DebugReportTimelineFiltersUiState(
                time = DebugReportTimeFilterUiState(
                    durationMs = 120_000,
                    lowerValueMs = 15_000,
                    upperValueMs = 90_000,
                    lowerValueText = "00:00:15.000",
                    upperValueText = "00:01:30.000",
                    isRangeSelectable = true,
                ),
                imageEvents = DebugReportEventsFilterUiState(isShown = true, filteredCount = 2),
                triggerEvents = DebugReportEventsFilterUiState(isShown = false, filteredCount = 0),
                hold = DebugReportHoldFilterUiState(showHoldChecks = true, showReleases = false),
            ),
            onSaveClicked = {},
            onDismissClicked = {},
            onTimeRangeChanged = { _, _ -> },
            onShowImageEventsChanged = {},
            onSelectImageEventsClicked = {},
            onShowTriggerEventsChanged = {},
            onSelectTriggerEventsClicked = {},
            onShowHoldChecksChanged = {},
            onShowReleasesChanged = {},
        )
    }
}
