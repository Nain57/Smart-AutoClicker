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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.CardStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R

/**
 * The events occurrences of the last debug report, in chronological order.
 *
 * @param onReportNotAvailable called when the report or its scenario can't be found anymore.
 * @param onOccurrenceClicked called when an occurrence with details is clicked.
 */
@Composable
internal fun DebugReportTimelinePage(
    onReportNotAvailable: () -> Unit,
    onOccurrenceClicked: (DebugReportTimelineEventOccurrenceItem) -> Unit,
    viewModel: DebugReportTimelineViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        if (uiState is DebugReportTimelineUiState.NotAvailable) onReportNotAvailable()
    }

    DebugReportTimeline(uiState = uiState, onOccurrenceClicked = onOccurrenceClicked)
}

@Composable
internal fun DebugReportTimeline(
    uiState: DebugReportTimelineUiState,
    onOccurrenceClicked: (DebugReportTimelineEventOccurrenceItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        DebugReportTimelineUiState.Loading -> Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        DebugReportTimelineUiState.NotAvailable -> Unit

        DebugReportTimelineUiState.Empty -> EmptyListContent(
            title = stringResource(R.string.title_event_occurrence_empty),
            description = stringResource(R.string.desc_event_occurrence_empty),
            modifier = modifier,
        )

        is DebugReportTimelineUiState.Available -> Box(modifier = modifier, propagateMinConstraints = true) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = KlickrTheme.spacing.l,
                    end = KlickrTheme.spacing.l,
                    top = KlickrTheme.spacing.s,
                    bottom = ListBottomPaddingWithFab,
                ),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                items(uiState.eventsOccurrences, key = { item -> item.id }) { item ->
                    TimelineOccurrenceItem(
                        item = item,
                        onClick = { onOccurrenceClicked(item) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            FastScroller(
                state = rememberFastScrollerState(listState),
                modifier = Modifier.matchParentSize(),
                label = { index -> uiState.eventsOccurrences.getOrNull(index)?.timeText },
            )
        }
    }
}

@Composable
private fun TimelineOccurrenceItem(
    item: DebugReportTimelineEventOccurrenceItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(
        modifier = modifier,
        style = CardStyle.Outlined,
        onClick = if (item.hasDetails) onClick else null,
        border = BorderStroke(OccurrenceBorderWidth, item.kind.color()),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(item.eventNameIconRes),
                contentDescription = null,
                modifier = Modifier.size(OccurrenceIconSize),
            )
            Spacer(modifier = Modifier.width(KlickrTheme.spacing.xs))
            Text(
                text = item.eventName,
                modifier = Modifier.weight(1f).padding(end = KlickrTheme.spacing.l),
                style = KlickrTheme.typography.listItemTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = item.timeText, style = MaterialTheme.typography.bodyMedium)
        }

        Row(
            modifier = Modifier.padding(top = KlickrTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
            ) {
                Text(text = item.occurrenceText, style = KlickrTheme.typography.listItemDescription)
                if (item.conditionsText.isNotEmpty()) {
                    Text(text = item.conditionsText, style = KlickrTheme.typography.listItemDescription)
                }
                if (item.actions.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
                        item.actions.forEach { action ->
                            Icon(
                                painter = painterResource(action.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(ActionIconSize),
                            )
                        }
                    }
                }
            }

            if (item.hasDetails) {
                Icon(painter = painterResource(R.drawable.ds_ic_chevron_right), contentDescription = null)
            }
        }
    }
}

@Composable
private fun DebugReportTimelineOccurrenceKind.color(): Color =
    when (this) {
        DebugReportTimelineOccurrenceKind.EVENT -> KlickrTheme.colors.debugTimelineEvent
        DebugReportTimelineOccurrenceKind.HOLD -> KlickrTheme.colors.debugTimelineHold
        DebugReportTimelineOccurrenceKind.RELEASE -> KlickrTheme.colors.debugTimelineRelease
    }

/** Keeps the last item above the filter floating action button. */
private val ListBottomPaddingWithFab = 88.dp
private val OccurrenceBorderWidth = 2.dp
private val OccurrenceIconSize = 20.dp
private val ActionIconSize = 24.dp

@ScreenPreviews
@Composable
private fun DebugReportTimelinePreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            DebugReportTimeline(
                uiState = DebugReportTimelineUiState.Available(
                    eventsOccurrences = listOf(
                        previewOccurrence(
                            id = 0,
                            name = "Collect the daily reward",
                            kind = DebugReportTimelineOccurrenceKind.EVENT,
                            conditionsText = "Reward button found",
                        ),
                        previewOccurrence(
                            id = 1,
                            name = "Hold the jump button",
                            kind = DebugReportTimelineOccurrenceKind.HOLD,
                        ),
                        previewOccurrence(
                            id = 2,
                            name = "Release the jump button",
                            kind = DebugReportTimelineOccurrenceKind.RELEASE,
                            hasDetails = false,
                        ),
                    ),
                    durationMs = 12_000,
                ),
                onOccurrenceClicked = {},
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun DebugReportTimelineEmptyPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            DebugReportTimeline(uiState = DebugReportTimelineUiState.Empty, onOccurrenceClicked = {})
        }
    }
}

private fun previewOccurrence(
    id: Int,
    name: String,
    kind: DebugReportTimelineOccurrenceKind,
    conditionsText: String = "",
    hasDetails: Boolean = true,
): DebugReportTimelineEventOccurrenceItem =
    DebugReportTimelineEventOccurrenceItem(
        id = id,
        scenarioId = 1L,
        eventName = name,
        eventNameIconRes = if (kind == DebugReportTimelineOccurrenceKind.EVENT) R.drawable.ic_screen_event
            else R.drawable.ic_hold_touch,
        kind = kind,
        hasDetails = hasDetails,
        timeText = "00:0$id.250",
        occurrenceText = "Frame #12$id",
        conditionsText = conditionsText,
        actions =
            if (kind == DebugReportTimelineOccurrenceKind.EVENT) listOf(
                DebugReportTimelineEventActionItem(0, R.drawable.ic_action_click),
                DebugReportTimelineEventActionItem(1, R.drawable.ic_action_pause),
            )
            else emptyList(),
        occurrence = DebugReportEventOccurrence.Event(
            eventId = 1L,
            relativeTimestampMs = id * 1000L,
            frameNumber = 120L + id,
            conditionsResults = emptyList(),
            counterChanges = emptyList(),
            eventStateChanges = emptyList(),
            eventGroupStateChanges = emptyList(),
        ),
    )
