/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogPage
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.smart.debugging.R
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.overview.DebugReportOverviewPage
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.DebugReportTimelineEventOccurrenceItem
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.DebugReportTimelinePage
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.DebugReportTimelineViewModel
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFiltersDestination

/** Displays the content of the last debug report. Closed automatically if there is no report available. */
internal data object DebugReportDestination : DialogDestination

enum class DebugReportPage(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    OVERVIEW(R.drawable.ic_debug_overview, R.string.menu_item_debug_report_overview),
    TIMELINE(R.drawable.ic_debug_timeline, R.string.menu_item_debug_report_timeline),
}

@Composable
internal fun DebugReportScreen(
    backStack: OverlayBackStack,
    viewModel: DebugReportViewModel = viewModel(),
    timelineViewModel: DebugReportTimelineViewModel = viewModel(),
) {
    var selectedPage by rememberSaveable { mutableStateOf(DebugReportPage.OVERVIEW) }

    val close: () -> Unit = {
        backStack.popUpTo(inclusive = true) { it === DebugReportDestination }
    }
    val onOccurrenceClicked: (DebugReportTimelineEventOccurrenceItem) -> Unit = {
        // TODO: DebugReportEventOccurrenceDetailsDialog and DebugReportHeldEventReleaseDetailsDialog are not
        //  migrated to the Compose overlays yet. Push the held event release details for a HeldEventCheck
        //  occurrence, the event occurrence details otherwise.
        Log.w(TAG, "Event occurrence details are not available yet")
    }
    val onFiltersClicked: () -> Unit = {
        backStack.push(
            destination = DebugReportTimelineFiltersDestination(
                reportDurationMs = timelineViewModel.getReportDurationMs(),
                currentFilters = timelineViewModel.getFilters(),
                onFiltersApplied = timelineViewModel::setFilters,
            ),
            displayOverCurrent = true,
        )
    }

    BackHandler(onBack = close)

    LaunchedEffect(viewModel) {
        viewModel.isDebugReportAvailable.collect { isAvailable ->
            if (!isAvailable) close()
        }
    }

    DebugReportDialog(
        selectedPage = selectedPage,
        onPageSelected = { selectedPage = it },
        onDismissClicked = dropUnlessResumed(block = close),
        floatingActionButton = { page ->
            when (page) {
                DebugReportPage.OVERVIEW -> Unit
                DebugReportPage.TIMELINE -> FiltersFab(onClick = dropUnlessResumed(block = onFiltersClicked))
            }
        },
    ) { page ->
        when (page) {
            DebugReportPage.OVERVIEW -> DebugReportOverviewPage(onReportNotAvailable = close)
            DebugReportPage.TIMELINE -> DebugReportTimelinePage(
                onReportNotAvailable = close,
                onOccurrenceClicked = onOccurrenceClicked,
                viewModel = timelineViewModel,
            )
        }
    }
}

@Composable
internal fun DebugReportDialog(
    selectedPage: DebugReportPage,
    onPageSelected: (DebugReportPage) -> Unit,
    onDismissClicked: () -> Unit,
    modifier: Modifier = Modifier,
    floatingActionButton: @Composable (DebugReportPage) -> Unit = {},
    content: @Composable (DebugReportPage) -> Unit,
) {
    NavigationDialogScaffold(
        title = stringResource(R.string.dialog_overlay_title_debug_report),
        onDismissClick = onDismissClicked,
        pages = DebugReportPage.entries.map { page ->
            NavigationDialogPage(icon = page.icon, label = stringResource(page.label))
        },
        selectedPage = selectedPage.ordinal,
        onPageSelected = { index -> onPageSelected(DebugReportPage.entries[index]) },
        modifier = modifier,
        floatingActionButton = { index -> floatingActionButton(DebugReportPage.entries[index]) },
        content = { index -> content(DebugReportPage.entries[index]) },
    )
}

@Composable
private fun FiltersFab(onClick: () -> Unit) {
    FabColumn {
        PrimaryFab(
            icon = R.drawable.ic_filter,
            contentDescription = stringResource(R.string.dialog_overlay_title_timeline_filters),
            onClick = onClick,
        )
    }
}

private const val TAG = "DebugReportDialog"

@ScreenPreviews
@Composable
private fun DebugReportDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        DebugReportDialog(
            selectedPage = DebugReportPage.TIMELINE,
            onPageSelected = {},
            onDismissClicked = {},
            floatingActionButton = { FiltersFab(onClick = {}) },
        ) {
            Text(text = "Page content")
        }
    }
}
