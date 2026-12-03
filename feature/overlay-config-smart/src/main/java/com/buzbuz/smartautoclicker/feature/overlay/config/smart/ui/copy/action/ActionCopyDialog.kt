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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.action

import android.content.Context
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
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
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
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.legacy.previewActionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.pushActionConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.common.CopyListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action.FixActionsCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Selects actions to copy into the edited event. The copies are added to the event before closing the dialog. The
 * event edition must be started before pushing it.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param onActionsCopied called with the copied actions, once they are added to the event and the dialog is closed.
 */
internal class ActionCopyDestination(
    val onActionsCopied: (List<Action>) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.ACTION_COPY
}

/** Push the [ActionCopyDestination], and open the configuration of the copied action if there is a single one. */
internal fun OverlayBackStack.pushActionCopy(context: Context, startActionEdition: (Action) -> Unit) {
    push(
        ActionCopyDestination { copiedActions ->
            copiedActions.singleOrNull()?.let { action -> pushActionConfig(context, action, startActionEdition) }
        }
    )
}

@Composable
internal fun ActionCopyScreen(
    backStack: OverlayBackStack,
    destination: ActionCopyDestination,
    viewModel: ActionCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    ActionCopyDialog(
        uiState = uiState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onDismissClicked = dropUnlessResumed(block = close),
        onActionClicked = viewModel::toggleCheckedForCopy,
        onCopyClicked = dropUnlessResumed {
            val saveAndClose: (List<Action>) -> Unit = { actions ->
                viewModel.saveCopyActions(actions)
                close()
                destination.onActionsCopied(actions)
            }

            val copyActions = viewModel.getActionsCopy()
            if (viewModel.actionsCopyShouldWarnUser(copyActions)) {
                backStack.push(
                    FixActionsCopyDestination(actionsToCopy = copyActions, onFixConfirmed = saveAndClose),
                    displayOverCurrent = true,
                )
                return@dropUnlessResumed
            }

            saveAndClose(copyActions)
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun ActionCopyDialog(
    uiState: ActionCopyUiState?,
    onSearchQueryChange: (String) -> Unit,
    onDismissClicked: () -> Unit,
    onActionClicked: (id: Identifier) -> Unit,
    onCopyClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        topBar = {
            SearchDialogTopBar(
                title = stringResource(R.string.dialog_overlay_title_copy_from),
                searchHint = stringResource(R.string.search_view_hint_action_copy),
                onSearchQueryChange = onSearchQueryChange,
                onDismissClick = onDismissClicked,
            ) {
                ActionIconButton(
                    icon = R.drawable.ds_ic_copy,
                    contentDescription = stringResource(R.string.content_desc_copy_button),
                    onClick = onCopyClicked,
                    style = IconButtonStyle.Filled,
                    enabled = uiState?.canBeCopied == true,
                )
            }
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
                ActionCopyGrid(items = uiState.items, onActionClicked = onActionClicked)

            else -> ActionCopyList(items = uiState.items, onActionClicked = onActionClicked)
        }
    }
}

@Composable
private fun ActionCopyList(
    items: List<ActionCopyItem>,
    onActionClicked: (id: Identifier) -> Unit,
) {
    Box(propagateMinConstraints = true) {
        val listState = rememberLazyListState()
        LazyColumn(state = listState) {
            itemsIndexed(items, key = { _, item -> item.listKey }) { index, item ->
                when (item) {
                    is ActionCopyItem.HeaderItem ->
                        ListHeader(title = stringResource(item.title), modifier = Modifier.animateItem())

                    is ActionCopyItem.ActionItem -> Column(modifier = Modifier.animateItem()) {
                        if (items.getOrNull(index - 1) is ActionCopyItem.ActionItem) HorizontalDivider()
                        ActionCopyListItem(item = item, onActionClicked = onActionClicked)
                    }
                }
            }
        }

        FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun ActionCopyGrid(
    items: List<ActionCopyItem>,
    onActionClicked: (id: Identifier) -> Unit,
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
                    if (item is ActionCopyItem.HeaderItem) GridItemSpan(maxLineSpan)
                    else GridItemSpan(1)
                },
            ) { item ->
                when (item) {
                    is ActionCopyItem.HeaderItem ->
                        ListHeader(title = stringResource(item.title), modifier = Modifier.animateItem())

                    // The item handles the click, the card only clips its ripple.
                    is ActionCopyItem.ActionItem -> ContentCard(
                        modifier = Modifier.fillMaxWidth().animateItem(),
                        contentPadding = PaddingValues(),
                    ) {
                        ActionCopyListItem(item = item, onActionClicked = onActionClicked, nameMaxLines = 2)
                    }
                }
            }
        }

        FastScroller(state = rememberFastScrollerState(gridState), modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun ActionCopyListItem(
    item: ActionCopyItem.ActionItem,
    onActionClicked: (id: Identifier) -> Unit,
    nameMaxLines: Int = 1,
) {
    CopyListItem(
        icon = item.uiAction.icon,
        name = item.uiAction.name,
        description = item.uiAction.description,
        isInError = item.uiAction.isInError,
        checked = item.checked,
        onClick = { onActionClicked(item.uiAction.id) },
        nameMaxLines = nameMaxLines,
    )
}

private val ActionItemMinWidth = 240.dp
private val ActionItemMaxWidth = 360.dp

private val ActionCopyItem.listKey: String
    get() = when (this) {
        is ActionCopyItem.HeaderItem -> "header/$title"
        is ActionCopyItem.ActionItem -> "action/${uiAction.id.listKey}"
    }

@ScreenPreviews
@Composable
private fun ActionCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            ActionCopyDialog(
                uiState = ActionCopyUiState(
                    items = listOf(
                        ActionCopyItem.HeaderItem(R.string.list_header_copy_action_this),
                        ActionCopyItem.ActionItem(
                            uiAction = previewActionItem(id = 1, name = "Wait for the popup", isInError = false),
                            checked = true,
                        ),
                        ActionCopyItem.HeaderItem(R.string.list_header_copy_action_all),
                        ActionCopyItem.ActionItem(
                            uiAction = previewActionItem(id = 2, name = "Click on the button", isInError = true),
                            checked = false,
                        ),
                        ActionCopyItem.ActionItem(
                            uiAction = previewActionItem(id = 3, name = "Wait again", isInError = false),
                            checked = false,
                        ),
                    ),
                    canBeCopied = true,
                ),
                onSearchQueryChange = {},
                onDismissClicked = {},
                onActionClicked = {},
                onCopyClicked = {},
            )
        }
    }
}
