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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.event

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R

/** The enabled state of the events after an event occurrence. */
@Composable
internal fun DebugEventsStatePage(viewModel: DebugEventsStateContentViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DebugEventsStateContent(uiState = uiState)
}

@Composable
internal fun DebugEventsStateContent(
    uiState: DebugEventsStateContentUiState,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        DebugEventsStateContentUiState.Loading -> Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        DebugEventsStateContentUiState.Empty -> EmptyListContent(
            title = stringResource(R.string.title_event_occurrence_empty),
            modifier = modifier,
        )

        is DebugEventsStateContentUiState.Available -> LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(bottom = KlickrTheme.spacing.s),
        ) {
            itemsIndexed(uiState.eventsState, key = { _, item -> item.key() }) { index, item ->
                when (item) {
                    is DebugEventStateItem.Header -> EventStateHeader(item)
                    is DebugEventStateItem.EventState -> Column {
                        if (uiState.eventsState.getOrNull(index - 1) is DebugEventStateItem.EventState) {
                            HorizontalDivider()
                        }
                        EventStateRow(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun EventStateHeader(item: DebugEventStateItem.Header) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = KlickrTheme.spacing.l, end = KlickrTheme.spacing.l, top = KlickrTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(item.icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(KlickrTheme.spacing.s))
        Text(
            text = stringResource(item.title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun EventStateRow(item: DebugEventStateItem.EventState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.eventName,
            modifier = Modifier.weight(1f).padding(end = KlickrTheme.spacing.l),
            style = KlickrTheme.typography.listItemTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (item.haveChanged) {
            EventStateIcon(isEnabled = !item.isEnabled)
            Text(text = stringResource(R.string.event_state_changed_separator), style = MaterialTheme.typography.bodyLarge)
        }
        EventStateIcon(isEnabled = item.isEnabled)
    }
}

@Composable
private fun EventStateIcon(isEnabled: Boolean) {
    Icon(painter = painterResource(isEnabled.toEventStateIcon()), contentDescription = null)
}

@DrawableRes
private fun Boolean.toEventStateIcon(): Int =
    if (this) R.drawable.ds_ic_confirm else R.drawable.ds_ic_cancel

private fun DebugEventStateItem.key(): String =
    when (this) {
        is DebugEventStateItem.Header -> "header_$title"
        is DebugEventStateItem.EventState -> key
    }

@ScreenPreviews
@Composable
private fun DebugEventsStateContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            DebugEventsStateContent(
                uiState = DebugEventsStateContentUiState.Available(
                    eventsState = listOf(
                        DebugEventStateItem.Header(title = R.string.item_event_state_header_image, icon = R.drawable.ic_condition),
                        DebugEventStateItem.EventState(
                            key = "image_1",
                            eventName = "Collect the daily reward",
                            isEnabled = true,
                            haveChanged = false,
                        ),
                        DebugEventStateItem.EventState(
                            key = "image_2",
                            eventName = "Close the popup",
                            isEnabled = false,
                            haveChanged = true,
                        ),
                        DebugEventStateItem.Header(
                            title = R.string.item_event_state_header_trigger,
                            icon = R.drawable.ic_trigger_event,
                        ),
                        DebugEventStateItem.EventState(
                            key = "trigger_3",
                            eventName = "Every minute",
                            isEnabled = true,
                            haveChanged = true,
                        ),
                    ),
                ),
            )
        }
    }
}
