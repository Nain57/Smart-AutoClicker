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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.eventgroup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.event.FixEventsCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.EventGroupListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.eventGroupDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Selects event groups to copy into the edited scenario. The copies, with their events, are added to the scenario
 * before closing the dialog.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param onEventGroupsCopied called with the copied groups, once they are added to the scenario and the dialog is
 * closed.
 */
internal class EventGroupCopyDestination(
    val onEventGroupsCopied: (List<EventGroup>) -> Unit = {},
) : DialogDestination

@Composable
internal fun EventGroupCopyScreen(
    backStack: OverlayBackStack,
    destination: EventGroupCopyDestination,
    viewModel: EventGroupCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    EventGroupCopyDialog(
        uiState = uiState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onDismissClicked = dropUnlessResumed(block = close),
        onGroupClicked = viewModel::toggleCheckedForCopy,
        onCopyClicked = dropUnlessResumed {
            val saveAndClose: (List<EventGroup>) -> Unit = { groups ->
                viewModel.saveCopyEventGroups(groups)
                close()
                destination.onEventGroupsCopied(groups)
            }

            val copyGroups = viewModel.getEventGroupsCopy()
            if (viewModel.eventGroupsCopyShouldWarnUser(copyGroups)) {
                backStack.push(
                    FixEventsCopyDestination(
                        eventsToCopy = copyGroups.flatMap { group -> group.events },
                        onFixConfirmed = { fixedEvents ->
                            saveAndClose(viewModel.applyFixedEvents(copyGroups, fixedEvents))
                        },
                    ),
                    displayOverCurrent = true,
                )
                return@dropUnlessResumed
            }

            saveAndClose(copyGroups)
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun EventGroupCopyDialog(
    uiState: EventGroupCopyUiState?,
    onSearchQueryChange: (String) -> Unit,
    onDismissClicked: () -> Unit,
    onGroupClicked: (EventGroup) -> Unit,
    onCopyClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        topBar = {
            SearchDialogTopBar(
                title = stringResource(R.string.dialog_overlay_title_copy_from),
                searchHint = stringResource(R.string.search_view_hint_event_group_copy),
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

            else -> Box(propagateMinConstraints = true) {
                val listState = rememberLazyListState()
                LazyColumn(state = listState) {
                    itemsIndexed(uiState.items, key = { _, item -> item.listKey }) { index, item ->
                        when (item) {
                            is EventGroupCopyItem.Header ->
                                ListHeader(title = stringResource(item.title), modifier = Modifier.animateItem())

                            is EventGroupCopyItem.GroupItem -> Column(modifier = Modifier.animateItem()) {
                                if (uiState.items.getOrNull(index - 1) is EventGroupCopyItem.GroupItem) HorizontalDivider()
                                EventGroupCopyListItem(item = item, onClick = { onGroupClicked(item.group) })
                            }
                        }
                    }
                }

                FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
            }
        }
    }
}

@Composable
private fun EventGroupCopyListItem(
    item: EventGroupCopyItem.GroupItem,
    onClick: () -> Unit,
) {
    EventGroupListItem(
        name = item.group.name,
        description = eventGroupDescription(
            eventsCount = item.group.events.size,
            isEnabledOnStart = item.group.enabledOnStart,
        ),
        haveError = item.haveError,
        onClick = onClick,
        isReorderable = false,
        trailingContent = {
            // The item handles the click: without onCheckedChange, the checkbox doesn't reserve a minimum touch
            // target size.
            Checkbox(checked = item.checked, onCheckedChange = null)
        },
    )
}

private val EventGroupCopyItem.listKey: String
    get() = when (this) {
        is EventGroupCopyItem.Header -> "header/$title"
        is EventGroupCopyItem.GroupItem -> "group/${group.id.listKey}"
    }

@ScreenPreviews
@Composable
private fun EventGroupCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        EventGroupCopyDialog(
            uiState = EventGroupCopyUiState(
                items = listOf(
                    EventGroupCopyItem.Header(R.string.list_header_copy_event_group_this),
                    EventGroupCopyItem.GroupItem(
                        group = previewGroup(id = 1, name = "Login flow", enabledOnStart = true),
                        haveError = false,
                        checked = true,
                    ),
                    EventGroupCopyItem.GroupItem(
                        group = previewGroup(id = 2, name = "Battle loop", enabledOnStart = false),
                        haveError = false,
                        checked = false,
                    ),
                    EventGroupCopyItem.Header(R.string.list_header_copy_event_group_other),
                    EventGroupCopyItem.GroupItem(
                        group = previewGroup(id = 3, name = "Shop refresh", enabledOnStart = true),
                        haveError = false,
                        checked = false,
                    ),
                ),
                canBeCopied = true,
            ),
            onSearchQueryChange = {},
            onDismissClicked = {},
            onGroupClicked = {},
            onCopyClicked = {},
        )
    }
}

private fun previewGroup(id: Long, name: String, enabledOnStart: Boolean): EventGroup =
    EventGroup(
        id = Identifier(id = id),
        scenarioId = Identifier(id = 1L),
        name = name,
        enabledOnStart = enabledOnStart,
        priority = id.toInt(),
        events = emptyList(),
    )
