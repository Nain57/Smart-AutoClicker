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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.scenario.actionlist

import android.graphics.Point

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ReorderableItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.rememberReorderableLazyListState
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.reorderableList
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.DumbActionListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.listKey
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.DumbActionDetails

/** The actions of the dumb scenario, in their execution order. They can be reordered with a long press and a drag. */
@Composable
internal fun DumbActionListPage(
    onActionClicked: (DumbAction) -> Unit,
    viewModel: DumbActionListViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DumbActionList(
        uiState = uiState,
        onActionClicked = onActionClicked,
        onActionsReordered = viewModel::updateDumbActionOrder,
    )
}

/** @param uiState the state of the list, null while it is loading. */
@Composable
internal fun DumbActionList(
    uiState: DumbActionListUiState?,
    onActionClicked: (DumbAction) -> Unit,
    onActionsReordered: (List<DumbActionDetails>) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        uiState == null -> Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        uiState.actions.isEmpty() -> EmptyListContent(
            title = stringResource(R.string.message_empty_dumb_action_list),
            description = stringResource(R.string.message_empty_secondary_dumb_action_list),
            modifier = modifier,
        )

        else -> ReorderableDumbActionList(uiState.actions, onActionClicked, onActionsReordered, modifier)
    }
}

@Composable
private fun ReorderableDumbActionList(
    actions: List<DumbActionDetails>,
    onActionClicked: (DumbAction) -> Unit,
    onActionsReordered: (List<DumbActionDetails>) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Moved immediately while dragging, the scenario is only updated once the action is dropped
    var orderedActions by remember(actions) { mutableStateOf(actions) }
    val reorderState = rememberReorderableLazyListState(
        onMove = { from, to -> orderedActions = orderedActions.toMutableList().apply { add(to, removeAt(from)) } },
        onMoveFinished = { onActionsReordered(orderedActions) },
    )

    Box(modifier = modifier, propagateMinConstraints = true) {
        LazyColumn(
            modifier = Modifier.reorderableList(reorderState),
            state = reorderState.lazyListState,
            contentPadding = PaddingValues(bottom = ListBottomPaddingWithFab),
        ) {
            itemsIndexed(orderedActions, key = { _, item -> item.action.id.listKey }) { index, item ->
                ReorderableItem(state = reorderState, key = item.action.id.listKey) { isDragged ->
                    Column {
                        DumbActionListItem(
                            details = item,
                            onClick = dropUnlessResumed { onActionClicked(item.action) },
                            isReorderable = true,
                        )
                        if (!isDragged && index < orderedActions.lastIndex) HorizontalDivider()
                    }
                }
            }
        }

        FastScroller(
            state = rememberFastScrollerState(reorderState.lazyListState),
            modifier = Modifier.matchParentSize(),
        )
    }
}

/** Bottom padding of a list displayed below the floating action buttons, to keep its last item reachable. */
private val ListBottomPaddingWithFab = 88.dp

@ScreenPreviews
@Composable
private fun DumbActionListPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            DumbActionList(
                uiState = DumbActionListUiState(
                    actions = listOf(
                        previewClickDetails(id = 1, name = "Click on the button", haveError = false),
                        previewClickDetails(id = 2, name = "Click on the reward", haveError = true),
                    ),
                    isCopyVisible = true,
                ),
                onActionClicked = {},
                onActionsReordered = {},
            )
        }
    }
}

private fun previewClickDetails(id: Long, name: String, haveError: Boolean): DumbActionDetails =
    DumbActionDetails(
        icon = R.drawable.ic_action_click,
        name = name,
        detailsText = if (haveError) "Invalid action" else "During 50 ms at [120, 450]",
        repeatCountText = "Repeat 1 times",
        haveError = haveError,
        action = DumbAction.DumbClick(
            id = Identifier(id = id),
            scenarioId = Identifier(id = 1L),
            name = name,
            position = Point(120, 450),
            pressDurationMs = 50,
            repeatCount = 1,
            isRepeatInfinite = false,
            repeatDelayMs = 0,
        ),
    )
