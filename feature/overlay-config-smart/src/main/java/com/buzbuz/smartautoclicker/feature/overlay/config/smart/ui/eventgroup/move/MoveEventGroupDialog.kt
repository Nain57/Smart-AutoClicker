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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.move

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogDismissIcon
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.config.EventGroupDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ListBottomPaddingWithFab
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.EventGroupListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.UiEventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.eventGroupDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Selects the event group to move events to, and moves them once selected. The scenario edition must be started
 * before pushing it. Push it over the current dialog, as the user goes back to it right after the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param sourceGroupId the group currently containing the events, not proposed as a target.
 * @param eventIds the identifiers of the events to move.
 * @param onEventsMoved called once the events are moved, after closing the dialog.
 */
internal class MoveEventGroupDestination(
    val sourceGroupId: Identifier,
    val eventIds: Set<Identifier>,
    val onEventsMoved: () -> Unit,
) : DialogDestination

@Composable
internal fun MoveEventGroupScreen(
    backStack: OverlayBackStack,
    destination: MoveEventGroupDestination,
    viewModel: MoveEventGroupViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    MoveEventGroupDialog(
        uiState = uiState,
        onBackClicked = dropUnlessResumed(block = close),
        onCreateClicked = dropUnlessResumed {
            viewModel.startNewEventGroupEdition()
            backStack.push(EventGroupDestination, displayOverCurrent = true)
        },
        onGroupClicked = { group ->
            viewModel.moveEventsTo(group)
            close()
            destination.onEventsMoved()
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun MoveEventGroupDialog(
    uiState: MoveEventGroupUiState?,
    onBackClicked: () -> Unit,
    onCreateClicked: () -> Unit,
    onGroupClicked: (UiEventGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_move_event_group),
        minHeight = KlickrTheme.dimensions.dialogSelectionMinHeight,
        dismissIcon = DialogDismissIcon.Back,
        onDismissClick = onBackClicked,
        modifier = modifier,
        floatingActionButton = {
            FabColumn {
                PrimaryFab(
                    icon = R.drawable.ds_ic_add,
                    contentDescription = stringResource(R.string.button_new_event_group),
                    onClick = onCreateClicked,
                )
            }
        },
    ) {
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.groups.isEmpty() -> EmptyListContent(
                title = stringResource(R.string.message_empty_move_event_group_title),
                description = stringResource(R.string.message_empty_move_event_group_desc),
            )

            else -> Box(propagateMinConstraints = true) {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = ListBottomPaddingWithFab),
                ) {
                    itemsIndexed(uiState.groups, key = { _, item -> item.group.id.listKey }) { index, item ->
                        Column {
                            EventGroupListItem(
                                name = item.name,
                                description = eventGroupDescription(item.eventsCount, item.isEnabledOnStart),
                                haveError = item.haveError,
                                onClick = dropUnlessResumed { onGroupClicked(item) },
                                isReorderable = false,
                            )
                            if (index < uiState.groups.lastIndex) HorizontalDivider()
                        }
                    }
                }

                FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun MoveEventGroupDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        MoveEventGroupDialog(
            uiState = MoveEventGroupUiState(
                groups = listOf(
                    previewGroup(id = 1, name = "Login flow", eventsCount = 3, isEnabledOnStart = true),
                    previewGroup(id = 2, name = "Battle loop", eventsCount = 6, isEnabledOnStart = false),
                    previewGroup(id = 3, name = "Shop refresh", eventsCount = 0, isEnabledOnStart = true),
                ),
            ),
            onBackClicked = {},
            onCreateClicked = {},
            onGroupClicked = {},
        )
    }
}

private fun previewGroup(id: Long, name: String, eventsCount: Int, isEnabledOnStart: Boolean): UiEventGroup =
    UiEventGroup(
        group = EventGroup(
            id = Identifier(id = id),
            scenarioId = Identifier(id = 1L),
            name = name,
            enabledOnStart = isEnabledOnStart,
            priority = id.toInt(),
            events = emptyList(),
        ),
        name = name,
        eventsCount = eventsCount,
        isEnabledOnStart = isEnabledOnStart,
        haveError = false,
        events = emptyList(),
    )
