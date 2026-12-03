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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.legacy

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SecondaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ReorderableItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.rememberReorderableLazyListState
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.reorderableList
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
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.pushActionConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionTypeSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.action.pushActionCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ListBottomPaddingWithFab
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * The actions of the edited event as a reorderable list, used instead of the actions brief when the legacy actions UI
 * is enabled in the settings. The event edition must be started before pushing it.
 */
internal data object SmartActionsLegacyDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.SMART_ACTIONS_LEGACY
}

@Composable
internal fun SmartActionsLegacyScreen(
    backStack: OverlayBackStack,
    viewModel: SmartActionsLegacyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === SmartActionsLegacyDestination } }

    BackHandler(onBack = close)

    SmartActionsLegacyDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onCreateClicked = dropUnlessResumed {
            backStack.pushActionTypeSelection(
                context = context,
                createAction = { type -> viewModel.createNewAction(context, type) },
                startActionEdition = viewModel::startActionEdition,
            )
        },
        onCopyClicked = dropUnlessResumed { backStack.pushActionCopy(context, viewModel::startActionEdition) },
        onActionClicked = { id ->
            viewModel.getAction(id)?.let { action ->
                backStack.pushActionConfig(context, action, viewModel::startActionEdition)
            }
        },
        onActionsReordered = viewModel::updateActionsOrder,
    )
}

/** Copy is not proposed, this dialog having its own copy button. */
private fun OverlayBackStack.pushActionTypeSelection(
    context: Context,
    createAction: (ActionType) -> Action,
    startActionEdition: (Action) -> Unit,
) {
    push(
        ActionTypeSelectionDestination(
            onTypeSelected = { type -> pushActionConfig(context, createAction(type), startActionEdition) },
        )
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun SmartActionsLegacyDialog(
    uiState: SmartActionsLegacyUiState?,
    onDismissClicked: () -> Unit,
    onCreateClicked: () -> Unit,
    onCopyClicked: () -> Unit,
    onActionClicked: (id: Identifier) -> Unit,
    onActionsReordered: (List<ActionUiItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.menu_item_title_actions),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        minHeight = KlickrTheme.dimensions.dialogNavigationMinHeight,
        floatingActionButton = {
            FabColumn(
                secondary =
                    if (uiState?.isCopyVisible == true) {
                        {
                            SecondaryFab(
                                icon = R.drawable.ds_ic_copy,
                                contentDescription = stringResource(R.string.content_desc_copy_button),
                                onClick = onCopyClicked,
                            )
                        }
                    } else null,
            ) {
                PrimaryFab(
                    icon = R.drawable.ds_ic_add,
                    contentDescription = stringResource(R.string.content_desc_add_button),
                    onClick = onCreateClicked,
                )
            }
        },
    ) {
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.actions.isEmpty() -> EmptyListContent(
                title = stringResource(R.string.message_empty_action_list_title),
                description = stringResource(R.string.message_empty_action_list_desc),
            )

            else -> ReorderableActionList(uiState.actions, onActionClicked, onActionsReordered)
        }
    }
}

@Composable
private fun ReorderableActionList(
    actions: List<ActionUiItem>,
    onActionClicked: (id: Identifier) -> Unit,
    onActionsReordered: (List<ActionUiItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Moved immediately while dragging, the event is only updated once the action is dropped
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
            itemsIndexed(orderedActions, key = { _, item -> item.id.listKey }) { index, item ->
                ReorderableItem(state = reorderState, key = item.id.listKey) { isDragged ->
                    Column {
                        SmartActionsLegacyListItem(
                            item = item,
                            onClick = dropUnlessResumed { onActionClicked(item.id) },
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

@ScreenPreviews
@Composable
private fun SmartActionsLegacyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        SmartActionsLegacyDialog(
            uiState = SmartActionsLegacyUiState(
                actions = listOf(
                    previewActionItem(id = 1, name = "Wait for the popup", isInError = false),
                    previewActionItem(id = 2, name = "Click on the button", isInError = true),
                ),
                isCopyVisible = true,
            ),
            onDismissClicked = {},
            onCreateClicked = {},
            onCopyClicked = {},
            onActionClicked = {},
            onActionsReordered = {},
        )
    }
}
