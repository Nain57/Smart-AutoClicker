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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.triggerevents

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.event.UiTriggerEvent
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.EventListItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.ListBottomPaddingWithFab
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.listKey

/** The trigger events of the scenario. */
@Composable
internal fun TriggerEventListPage(
    onEventClicked: (TriggerEvent) -> Unit,
    viewModel: TriggerEventListViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TriggerEventList(uiState = uiState, onEventClicked = onEventClicked)
}

/** @param uiState the state of the list, null while it is loading. */
@Composable
internal fun TriggerEventList(
    uiState: TriggerEventListUiState?,
    onEventClicked: (TriggerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        uiState == null -> Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        uiState.events.isEmpty() -> EmptyListContent(
            title = stringResource(R.string.message_empty_trigger_event_list_title),
            description = stringResource(R.string.message_empty_trigger_event_list_desc),
            modifier = modifier,
        )

        else -> LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(bottom = ListBottomPaddingWithFab),
        ) {
            itemsIndexed(uiState.events, key = { _, item -> item.event.id.listKey }) { index, item ->
                EventListItem(
                    name = item.name,
                    enabledOnStartText = item.enabledOnStartTextRes,
                    enabledOnStartIcon = item.enabledOnStartIconRes,
                    actionsCount = item.actionsCountText,
                    conditionsCount = item.conditionsCountText,
                    conditionIcon = R.drawable.ic_trigger_condition,
                    haveError = item.haveError,
                    onClick = dropUnlessResumed { onEventClicked(item.event) },
                )
                if (index < uiState.events.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TriggerEventListPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            TriggerEventList(
                uiState = TriggerEventListUiState(
                    events = listOf(
                        previewTriggerEvent(id = 1, name = "Every 10 minutes", haveError = false),
                        previewTriggerEvent(id = 2, name = "Counter reached", haveError = true),
                    ),
                    isCopyVisible = true,
                ),
                onEventClicked = {},
            )
        }
    }
}

private fun previewTriggerEvent(id: Long, name: String, haveError: Boolean): UiTriggerEvent =
    UiTriggerEvent(
        event = TriggerEvent(
            id = Identifier(id = id),
            scenarioId = Identifier(id = 1L),
            name = name,
            conditionOperator = 1,
        ),
        name = name,
        conditionsCountText = "1",
        actionsCountText = "2",
        enabledOnStartTextRes = R.string.item_event_desc_enabled_children,
        enabledOnStartIconRes = R.drawable.ic_confirm,
        haveError = haveError,
    )
