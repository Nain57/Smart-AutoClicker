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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogPage
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details.condition.DebugConditionPage
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details.counter.DebugCounterStatePage
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details.event.DebugEventsStatePage

/**
 * Displays the details of an event occurrence of the last debug report. For a [DebugReportEventOccurrence.HeldEventCheck],
 * only the conditions results keeping the event held or causing its release are displayed.
 * Push it over the current dialog, as the user goes back to the report right after.
 *
 * @param scenarioId the database id of the scenario of the report.
 * @param occurrence the occurrence to display the details of.
 */
internal class DebugReportEventOccurrenceDetailsDestination(
    val scenarioId: Long,
    val occurrence: DebugReportEventOccurrence,
) : DialogDestination

@Composable
internal fun DebugReportEventOccurrenceDetailsScreen(
    backStack: OverlayBackStack,
    destination: DebugReportEventOccurrenceDetailsDestination,
    viewModel: DebugReportEventOccurrenceDetailsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedPage by rememberSaveable { mutableStateOf(DebugReportEventOccurrencePage.CONDITIONS) }

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    DebugReportEventOccurrenceDetailsDialog(
        uiState = uiState,
        selectedPage = selectedPage,
        onPageSelected = { selectedPage = it },
        onDismissClicked = dropUnlessResumed(block = close),
    ) { page ->
        when (page) {
            DebugReportEventOccurrencePage.CONDITIONS -> DebugConditionPage()
            DebugReportEventOccurrencePage.EVENTS_STATE -> DebugEventsStatePage()
            DebugReportEventOccurrencePage.COUNTERS -> DebugCounterStatePage()
        }
    }
}

@Composable
internal fun DebugReportEventOccurrenceDetailsDialog(
    uiState: DebugReportEventOccurrenceUiState,
    selectedPage: DebugReportEventOccurrencePage,
    onPageSelected: (DebugReportEventOccurrencePage) -> Unit,
    onDismissClicked: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (DebugReportEventOccurrencePage) -> Unit,
) {
    val pages = uiState.pages
    if (pages.size == 1) {
        DialogScaffold(
            title = uiState.dialogTitle,
            onDismissClick = onDismissClicked,
            modifier = modifier,
        ) {
            content(pages.first())
        }
        return
    }

    NavigationDialogScaffold(
        title = uiState.dialogTitle,
        onDismissClick = onDismissClicked,
        pages = pages.map { page -> NavigationDialogPage(icon = page.icon, label = stringResource(page.label)) },
        selectedPage = pages.indexOf(selectedPage).coerceAtLeast(0),
        onPageSelected = { index -> onPageSelected(pages[index]) },
        modifier = modifier,
        content = { index -> content(pages[index]) },
    )
}

@ScreenPreviews
@Composable
private fun DebugReportEventOccurrenceDetailsDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        DebugReportEventOccurrenceDetailsDialog(
            uiState = DebugReportEventOccurrenceUiState(
                dialogTitle = "Collect the daily reward",
                pages = DebugReportEventOccurrencePage.entries,
            ),
            selectedPage = DebugReportEventOccurrencePage.EVENTS_STATE,
            onPageSelected = {},
            onDismissClicked = {},
        ) {
            Text(text = "Page content")
        }
    }
}
