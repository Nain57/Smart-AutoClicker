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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.copy.action

import android.content.Context
import android.content.res.Configuration
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SearchDialogTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ListHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.action.legacy.previewActionItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.action.pushActionConfig
import com.buzbuz.smartautoclicker.feature.smart.config.ui.copy.common.CopyListItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.listKey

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
) : DialogDestination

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
            val copyActions = viewModel.getActionsCopy()
            if (viewModel.actionsCopyShouldWarnUser(copyActions)) {
                onActionsCopyFixRequired()
                return@dropUnlessResumed
            }

            viewModel.saveCopyActions(copyActions)
            close()
            destination.onActionsCopied(copyActions)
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
                    icon = R.drawable.ic_copy,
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

            else -> LazyColumn {
                itemsIndexed(uiState.items, key = { _, item -> item.listKey }) { index, item ->
                    when (item) {
                        is ActionCopyItem.HeaderItem ->
                            ListHeader(title = stringResource(item.title), modifier = Modifier.animateItem())

                        is ActionCopyItem.ActionItem -> Column(modifier = Modifier.animateItem()) {
                            if (uiState.items.getOrNull(index - 1) is ActionCopyItem.ActionItem) HorizontalDivider()
                            CopyListItem(
                                icon = item.uiAction.icon,
                                name = item.uiAction.name,
                                description = item.uiAction.description,
                                isInError = item.uiAction.isInError,
                                checked = item.checked,
                                onClick = { onActionClicked(item.uiAction.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val ActionCopyItem.listKey: String
    get() = when (this) {
        is ActionCopyItem.HeaderItem -> "header/$title"
        is ActionCopyItem.ActionItem -> "action/${uiAction.id.listKey}"
    }

// TODO: FixActionsCopyDialog not migrated to the Compose overlays yet. Push it with the actions copy, and once the fix
//  is confirmed with the fixed actions, save them with ActionCopyViewModel.saveCopyActions, close this dialog and
//  notify ActionCopyDestination.onActionsCopied.
private fun onActionsCopyFixRequired() {
    Log.w(TAG, "Actions copy fix is not available yet")
}

private const val TAG = "ActionCopyDialog"

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ActionCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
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
