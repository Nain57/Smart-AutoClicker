/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy

import android.graphics.Point

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SearchDialogTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.BoundedSizeGridCells
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ListHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.DumbActionListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.listKey
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.pushDumbActionEdition

/**
 * Selects an action to copy into the edited dumb scenario. The dumb scenario edition must be started before pushing it.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param onDumbActionCopied called with the copy of the selected action, once the dialog is closed. The copy is not
 * added to the edited scenario.
 */
internal class DumbActionCopyDestination(
    val onDumbActionCopied: (DumbAction) -> Unit,
) : DialogDestination

/**
 * Push the [DumbActionCopyDestination], then the configuration of the copied action.
 *
 * @param onCopySaved called with the copied action once its configuration is saved: it must be added to the scenario.
 */
internal fun OverlayBackStack.pushDumbActionCopy(onCopySaved: (DumbAction) -> Unit) {
    push(
        DumbActionCopyDestination { copiedAction ->
            // The copy isn't in the scenario yet, deleting it is discarding it.
            pushDumbActionEdition(action = copiedAction, onSaved = onCopySaved, onDeleted = {})
        }
    )
}

@Composable
internal fun DumbActionCopyScreen(
    backStack: OverlayBackStack,
    destination: DumbActionCopyDestination,
    viewModel: DumbActionCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    DumbActionCopyDialog(
        uiState = uiState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onDismissClicked = dropUnlessResumed(block = close),
        onActionClicked = { action ->
            val copy = viewModel.createDumbActionCopy(action)
            close()
            destination.onDumbActionCopied(copy)
        },
    )
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param onActionClicked called with the selected action, ignored if the dialog isn't resumed.
 */
@Composable
internal fun DumbActionCopyDialog(
    uiState: DumbActionCopyUiState?,
    onSearchQueryChange: (String) -> Unit,
    onDismissClicked: () -> Unit,
    onActionClicked: (DumbAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        topBar = {
            SearchDialogTopBar(
                title = stringResource(R.string.dialog_overlay_title_copy_from),
                searchHint = stringResource(R.string.search_view_hint_dumb_action_copy),
                onSearchQueryChange = onSearchQueryChange,
                onDismissClick = onDismissClicked,
            )
        },
        modifier = modifier,
        minHeight = KlickrTheme.dimensions.dialogNavigationMinHeight,
    ) {
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.items.isEmpty() -> EmptyListContent(title = stringResource(R.string.message_empty_copy))

            LocalDialogSizeClass.current.isTwoPanes ->
                DumbActionCopyGrid(items = uiState.items, onActionClicked = onActionClicked)

            else -> DumbActionCopyList(items = uiState.items, onActionClicked = onActionClicked)
        }
    }
}

@Composable
private fun DumbActionCopyList(
    items: List<DumbActionCopyItem>,
    onActionClicked: (DumbAction) -> Unit,
) {
    Box(propagateMinConstraints = true) {
        val listState = rememberLazyListState()
        LazyColumn(state = listState) {
            itemsIndexed(items, key = { _, item -> item.listKey }) { index, item ->
                when (item) {
                    is DumbActionCopyItem.HeaderItem ->
                        ListHeader(title = stringResource(item.title), modifier = Modifier.animateItem())

                    is DumbActionCopyItem.DumbActionItem -> Column(modifier = Modifier.animateItem()) {
                        if (items.getOrNull(index - 1) is DumbActionCopyItem.DumbActionItem) HorizontalDivider()
                        DumbActionListItem(
                            details = item.dumbActionDetails,
                            onClick = dropUnlessResumed { onActionClicked(item.dumbActionDetails.action) },
                        )
                    }
                }
            }
        }

        FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun DumbActionCopyGrid(
    items: List<DumbActionCopyItem>,
    onActionClicked: (DumbAction) -> Unit,
) {
    Box(propagateMinConstraints = true) {
        val gridState = rememberLazyGridState()
        LazyVerticalGrid(
            columns = BoundedSizeGridCells(minSize = ActionItemMinWidth, maxSize = ActionItemMaxWidth),
            state = gridState,
            contentPadding = PaddingValues(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            items(
                items = items,
                key = { item -> item.listKey },
                span = { item ->
                    if (item is DumbActionCopyItem.HeaderItem) GridItemSpan(maxLineSpan)
                    else GridItemSpan(1)
                },
            ) { item ->
                when (item) {
                    is DumbActionCopyItem.HeaderItem ->
                        ListHeader(title = stringResource(item.title), modifier = Modifier.animateItem())

                    // The item handles the click, the card only clips its ripple.
                    is DumbActionCopyItem.DumbActionItem -> ContentCard(
                        modifier = Modifier.fillMaxWidth().animateItem(),
                        contentPadding = PaddingValues(),
                    ) {
                        DumbActionListItem(
                            details = item.dumbActionDetails,
                            onClick = dropUnlessResumed { onActionClicked(item.dumbActionDetails.action) },
                        )
                    }
                }
            }
        }

        FastScroller(state = rememberFastScrollerState(gridState), modifier = Modifier.matchParentSize())
    }
}

private val ActionItemMinWidth = 240.dp
private val ActionItemMaxWidth = 360.dp

private val DumbActionCopyItem.listKey: String
    get() = when (this) {
        is DumbActionCopyItem.HeaderItem -> "header/$title"
        is DumbActionCopyItem.DumbActionItem -> "action/${dumbActionDetails.action.id.listKey}"
    }

@ScreenPreviews
@Composable
private fun DumbActionCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            DumbActionCopyDialog(
                uiState = DumbActionCopyUiState(
                    items = listOf(
                        DumbActionCopyItem.HeaderItem(R.string.list_header_copy_dumb_action_this),
                        previewCopyItem(id = 1, name = "Click on the button", haveError = false),
                        DumbActionCopyItem.HeaderItem(R.string.list_header_copy_dumb_action_all),
                        previewCopyItem(id = 2, name = "Click on the reward", haveError = true),
                        previewCopyItem(id = 3, name = "Click on close", haveError = false),
                    ),
                ),
                onSearchQueryChange = {},
                onDismissClicked = {},
                onActionClicked = {},
            )
        }
    }
}

private fun previewCopyItem(id: Long, name: String, haveError: Boolean): DumbActionCopyItem.DumbActionItem =
    DumbActionCopyItem.DumbActionItem(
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
    )
