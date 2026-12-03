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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.message

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SearchDialogTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ListHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.selection.SelectableListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.ThirdPartyAppUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.ThirdPartyMessageGroup

/**
 * Selects a message exchanged with a third party app. Push it over the current dialog, as the user goes back to it right
 * after the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param titleRes what a message is for the app.
 * @param messageGroups the messages that can be selected.
 * @param currentMessage the message when the dialog is opened.
 * @param onMessageSelected called with the selected message, before closing the dialog.
 */
internal class ThirdPartyMessageSelectionDestination(
    @param:StringRes val titleRes: Int,
    val messageGroups: List<ThirdPartyMessageGroup>,
    val currentMessage: String,
    val onMessageSelected: (String) -> Unit,
) : DialogDestination

/** Push the selection of the message exchanged with a third party app over the current dialog. */
internal fun OverlayBackStack.pushThirdPartyMessageSelection(
    app: ThirdPartyAppUiState,
    onMessageSelected: (String) -> Unit,
) {
    push(
        ThirdPartyMessageSelectionDestination(
            titleRes = app.texts.messageLabelRes,
            messageGroups = app.messageGroups,
            currentMessage = app.message,
            onMessageSelected = onMessageSelected,
        ),
        displayOverCurrent = true,
    )
}

@Composable
internal fun ThirdPartyMessageSelectionScreen(
    backStack: OverlayBackStack,
    destination: ThirdPartyMessageSelectionDestination,
    viewModel: ThirdPartyMessageSelectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    ThirdPartyMessageSelectionDialog(
        title = stringResource(destination.titleRes),
        uiState = uiState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onDismissClicked = dropUnlessResumed(block = close),
        onMessageClicked = { message ->
            destination.onMessageSelected(message)
            close()
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun ThirdPartyMessageSelectionDialog(
    title: String,
    uiState: ThirdPartyMessageSelectionUiState?,
    onSearchQueryChange: (String) -> Unit,
    onDismissClicked: () -> Unit,
    onMessageClicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        topBar = {
            SearchDialogTopBar(
                title = title,
                searchHint = stringResource(R.string.search_view_hint_third_party_message),
                onSearchQueryChange = onSearchQueryChange,
                onDismissClick = onDismissClicked,
            )
        },
        modifier = modifier,
    ) {
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.groups.isEmpty() -> EmptyListContent(
                title = stringResource(R.string.message_empty_third_party_message),
            )

            else -> ThirdPartyMessageList(
                groups = uiState.groups,
                selectedMessage = uiState.selectedMessage,
                onMessageClicked = onMessageClicked,
            )
        }
    }
}

@Composable
private fun ThirdPartyMessageList(
    groups: List<ThirdPartyMessageGroup>,
    selectedMessage: String,
    onMessageClicked: (String) -> Unit,
) {
    // The group of each item of the list, headers included
    val sectionLabels = remember(groups) {
        groups.flatMap { group -> List(group.messages.size + if (group.name != null) 1 else 0) { group.name } }
    }

    Box(propagateMinConstraints = true) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = KlickrTheme.spacing.s),
        ) {
            groups.forEach { group ->
                if (group.name != null) {
                    item { ListHeader(title = group.name) }
                }

                // No keys, nothing prevents an app from having several messages with the same name
                itemsIndexed(group.messages) { index, message ->
                    Column {
                        if (index > 0) HorizontalDivider()
                        SelectableListItem(
                            title = message,
                            isSelected = message == selectedMessage,
                            onClick = { onMessageClicked(message) },
                        )
                    }
                }
            }
        }

        FastScroller(
            state = rememberFastScrollerState(listState),
            modifier = Modifier.matchParentSize(),
            label = { index -> sectionLabels.getOrNull(index) },
        )
    }
}

@ScreenPreviews
@Composable
private fun ThirdPartyMessageSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ThirdPartyMessageSelectionDialog(
            title = "Task",
            uiState = ThirdPartyMessageSelectionUiState(
                groups = listOf(
                    ThirdPartyMessageGroup(null, listOf("Alone")),
                    ThirdPartyMessageGroup("Home", listOf("Morning routine", "Night mode")),
                    ThirdPartyMessageGroup("Work", listOf("Silent mode")),
                ),
                selectedMessage = "Night mode",
            ),
            onSearchQueryChange = {},
            onDismissClicked = {},
            onMessageClicked = {},
        )
    }
}
