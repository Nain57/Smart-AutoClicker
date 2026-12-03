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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.counter

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R

/** The values of the counters after an event occurrence. */
@Composable
internal fun DebugCounterStatePage(viewModel: DebugCounterStateContentViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DebugCounterStateContent(uiState = uiState)
}

@Composable
internal fun DebugCounterStateContent(
    uiState: DebugCounterStateContentUiState,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        DebugCounterStateContentUiState.Loading -> Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        DebugCounterStateContentUiState.Empty -> EmptyListContent(
            title = stringResource(R.string.title_event_occurrence_counters_empty),
            description = stringResource(R.string.desc_event_occurrence_counters_empty),
            modifier = modifier,
        )

        is DebugCounterStateContentUiState.Available -> Box(modifier = modifier, propagateMinConstraints = true) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = KlickrTheme.spacing.s),
            ) {
                itemsIndexed(uiState.countersState, key = { _, item -> item.counterName }) { index, item ->
                    Column {
                        if (index > 0) HorizontalDivider()
                        CounterStateRow(item)
                    }
                }
            }

            FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
        }
    }
}

@Composable
private fun CounterStateRow(item: CounterStateItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.counterName,
            modifier = Modifier.weight(1f).padding(end = KlickrTheme.spacing.l),
            style = KlickrTheme.typography.listItemTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(text = item.valueText, style = MaterialTheme.typography.bodyLarge)
    }
}

@ScreenPreviews
@Composable
private fun DebugCounterStateContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            DebugCounterStateContent(
                uiState = DebugCounterStateContentUiState.Available(
                    countersState = listOf(
                        CounterStateItem(counterName = "Collected rewards", valueText = "125 » 126"),
                        CounterStateItem(counterName = "Level", valueText = "12"),
                    ),
                ),
            )
        }
    }
}
