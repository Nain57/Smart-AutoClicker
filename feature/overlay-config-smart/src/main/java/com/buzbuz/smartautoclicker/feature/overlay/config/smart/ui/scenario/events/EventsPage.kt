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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryExtendedFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SecondaryExtendedFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SecondaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ReorderableItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.rememberReorderableLazyListState
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.reorderableList
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.EventListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ListBottomPaddingWithFab
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/** User interactions of the [EventsPage]. */
internal data class EventsPageActions(
    val onEventClicked: (Event) -> Unit,
    val onNewEventClicked: (EventGroup) -> Unit,
    val onEventCopyClicked: (EventGroup) -> Unit,
    val onNewGroupClicked: () -> Unit,
    val onGroupCopyClicked: () -> Unit,
    val onGroupConfigClicked: (EventGroup) -> Unit,
    val onEventsMoveConfirmed: (sourceGroup: EventGroup, eventIds: Set<Identifier>, onEventsMoved: () -> Unit) -> Unit,
)

/**
 * The event groups of the scenario, and the events of the selected one.
 *
 * In a compact dialog, the groups list is displayed first, and the events of a group slide in to replace it once it is
 * clicked. In a wide dialog, both are displayed side by side, and the first group is selected by default.
 *
 * The floating action buttons are part of the page, as they depend on the displayed pane.
 */
@Composable
internal fun EventsPage(
    actions: EventsPageActions,
    viewModel: EventsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isTwoPanes = LocalDialogSizeClass.current.isTwoPanes

    LaunchedEffect(isTwoPanes, uiState) {
        val state = uiState ?: return@LaunchedEffect
        if (isTwoPanes && state.selectedGroup == null) state.groups.firstOrNull()?.let(viewModel::selectGroup)
    }

    // Only the selected page is composed: leaving the events tab disposes it
    DisposableEffect(viewModel) {
        onDispose(viewModel::stopEventsMove)
    }

    // Registered after the dialog one, it closes the group events instead of the dialog
    BackHandler(enabled = !isTwoPanes && uiState?.selectedGroup != null) {
        viewModel.selectGroup(null)
    }
    // Registered last, it leaves the events move before anything else
    BackHandler(enabled = uiState?.isMovingEvents == true, onBack = viewModel::stopEventsMove)

    EventsContent(
        uiState = uiState,
        isTwoPanes = isTwoPanes,
        actions = actions,
        moveActions = EventsMoveActions(
            onMoveStart = viewModel::startEventsMove,
            onEventToggled = viewModel::toggleEventMoveSelection,
            onMoveConfirmed = {
                val state = viewModel.uiState.value
                val group = state?.selectedGroup?.group
                val selection = state?.eventsMoveSelection
                if (group != null && !selection.isNullOrEmpty()) {
                    actions.onEventsMoveConfirmed(group, selection, viewModel::stopEventsMove)
                }
            },
            onMoveDiscarded = viewModel::stopEventsMove,
        ),
        onGroupSelected = viewModel::selectGroup,
        onGroupsReordered = viewModel::updateGroupsPriority,
        onEventsReordered = viewModel::updateEventsPriority,
    )
}

/** User interactions with the selection of the events to move to another group. */
internal data class EventsMoveActions(
    val onMoveStart: () -> Unit,
    val onEventToggled: (UiGroupEvent) -> Unit,
    val onMoveConfirmed: () -> Unit,
    val onMoveDiscarded: () -> Unit,
)

/**
 * @param uiState the state of the page, null while it is loading.
 * @param isTwoPanes true to display the groups and the selected group events side by side.
 * @param onGroupSelected called with the group to display the events of, or null to go back to the groups list.
 */
@Composable
internal fun EventsContent(
    uiState: EventsUiState?,
    isTwoPanes: Boolean,
    actions: EventsPageActions,
    moveActions: EventsMoveActions,
    onGroupSelected: (UiEventGroup?) -> Unit,
    onGroupsReordered: (List<UiEventGroup>) -> Unit,
    onEventsReordered: (UiEventGroup, List<UiGroupEvent>) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState == null) {
        Box(modifier = modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
        return
    }

    val groupsPane: @Composable (Modifier) -> Unit = { paneModifier ->
        EventGroupsPane(
            groups = uiState.groups,
            selectedGroup = uiState.selectedGroup.takeIf { isTwoPanes },
            isTwoPanes = isTwoPanes,
            isCopyVisible = uiState.isCopyVisible,
            onGroupClicked = onGroupSelected,
            onGroupsReordered = onGroupsReordered,
            onNewGroupClicked = actions.onNewGroupClicked,
            onGroupCopyClicked = actions.onGroupCopyClicked,
            modifier = paneModifier,
        )
    }
    val eventsPane: @Composable (UiEventGroup?, Modifier) -> Unit = { group, paneModifier ->
        GroupEventsPane(
            group = group,
            scenarioHasEvents = uiState.scenarioHasEvents,
            isTwoPanes = isTwoPanes,
            isCopyVisible = uiState.isCopyVisible,
            moveSelection = uiState.eventsMoveSelection,
            actions = actions,
            moveActions = moveActions,
            onBackClicked = { onGroupSelected(null) },
            onEventsReordered = onEventsReordered,
            modifier = paneModifier,
        )
    }

    if (isTwoPanes) {
        Row(modifier = modifier.fillMaxSize()) {
            groupsPane(Modifier.weight(GROUPS_PANE_WEIGHT))
            VerticalDivider()
            eventsPane(uiState.selectedGroup, Modifier.weight(1f - GROUPS_PANE_WEIGHT))
        }
        return
    }

    // Keyed on the presence of a group only: updates of the displayed group must not replay the slide. The exiting
    // events pane keeps the group it was displaying, as the selection is already null when going back.
    AnimatedContent(
        targetState = uiState.selectedGroup,
        modifier = modifier.fillMaxSize(),
        contentKey = { group -> group != null },
        transitionSpec = {
            if (targetState != null) {
                slideInHorizontally { width -> width } togetherWith slideOutHorizontally { width -> -width }
            } else {
                slideInHorizontally { width -> -width } togetherWith slideOutHorizontally { width -> width }
            }
        },
        label = "EventsPaneTransition",
    ) { group ->
        if (group != null) eventsPane(group, Modifier.fillMaxSize())
        else groupsPane(Modifier.fillMaxSize())
    }
}

@Composable
private fun EventGroupsPane(
    groups: List<UiEventGroup>,
    selectedGroup: UiEventGroup?,
    isTwoPanes: Boolean,
    isCopyVisible: Boolean,
    onGroupClicked: (UiEventGroup) -> Unit,
    onGroupsReordered: (List<UiEventGroup>) -> Unit,
    onNewGroupClicked: () -> Unit,
    onGroupCopyClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxHeight()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.list_header_event_groups, groups.size).uppercase(),
                modifier = Modifier.padding(
                    start = KlickrTheme.spacing.l,
                    end = KlickrTheme.spacing.l,
                    top = KlickrTheme.spacing.l,
                    bottom = KlickrTheme.spacing.s,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (groups.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EventsEmptyContent(
                        icon = R.drawable.ic_event_group_add,
                        title = stringResource(R.string.message_empty_event_groups_title),
                        description = stringResource(R.string.message_empty_event_groups_desc),
                    )
                }
            } else {
                ReorderableGroupList(
                    groups = groups,
                    selectedGroup = selectedGroup,
                    isTwoPanes = isTwoPanes,
                    onGroupClicked = onGroupClicked,
                    onGroupsReordered = onGroupsReordered,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val fabModifier = Modifier.align(Alignment.BottomEnd).padding(KlickrTheme.spacing.l)
        if (isTwoPanes) {
            Row(
                modifier = fabModifier,
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                copyFab(isCopyVisible, onGroupCopyClicked)?.invoke()
                SecondaryExtendedFab(
                    icon = R.drawable.ds_ic_add,
                    text = stringResource(R.string.button_new_event_group),
                    onClick = dropUnlessResumed(block = onNewGroupClicked),
                )
            }
        } else {
            FabColumn(
                modifier = fabModifier,
                horizontalAlignment = Alignment.End,
                secondary = copyFab(isCopyVisible, onGroupCopyClicked),
            ) {
                PrimaryExtendedFab(
                    icon = R.drawable.ds_ic_add,
                    text = stringResource(R.string.button_new_event_group),
                    onClick = dropUnlessResumed(block = onNewGroupClicked),
                )
            }
        }
    }
}

@Composable
private fun ReorderableGroupList(
    groups: List<UiEventGroup>,
    selectedGroup: UiEventGroup?,
    isTwoPanes: Boolean,
    onGroupClicked: (UiEventGroup) -> Unit,
    onGroupsReordered: (List<UiEventGroup>) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Moved immediately while dragging, the scenario is only updated once the group is dropped
    var orderedGroups by remember(groups) { mutableStateOf(groups) }
    val reorderState = rememberReorderableLazyListState(
        onMove = { from, to ->
            // The order description below the groups can be dragged over, but not replaced
            if (to in orderedGroups.indices) {
                orderedGroups = orderedGroups.toMutableList().apply { add(to, removeAt(from)) }
            }
        },
        onMoveFinished = { onGroupsReordered(orderedGroups) },
    )

    Box(modifier = modifier, propagateMinConstraints = true) {
        LazyColumn(
            modifier = Modifier.reorderableList(reorderState),
            state = reorderState.lazyListState,
            contentPadding = PaddingValues(bottom = ListBottomPaddingWithFab),
        ) {
            itemsIndexed(orderedGroups, key = { _, item -> item.group.id.groupListKey }) { index, item ->
                ReorderableItem(state = reorderState, key = item.group.id.groupListKey) { isDragged ->
                    Column {
                        EventGroupListItem(
                            name = item.name,
                            description = eventGroupDescription(item.eventsCount, item.isEnabledOnStart),
                            haveError = item.haveError,
                            onClick = dropUnlessResumed { onGroupClicked(item) },
                            modifier = if (isTwoPanes) Modifier.padding(horizontal = KlickrTheme.spacing.s) else Modifier,
                            isSelected = isTwoPanes && item.group.id == selectedGroup?.group?.id,
                            showChevron = !isTwoPanes,
                        )
                        if (!isTwoPanes && !isDragged) HorizontalDivider()
                    }
                }
            }

            item(key = GROUPS_ORDER_DESCRIPTION_KEY) {
                Text(
                    text = stringResource(R.string.message_event_groups_order),
                    modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        FastScroller(
            state = rememberFastScrollerState(reorderState.lazyListState),
            modifier = Modifier.matchParentSize(),
        )
    }
}

@Composable
private fun GroupEventsPane(
    group: UiEventGroup?,
    scenarioHasEvents: Boolean,
    isTwoPanes: Boolean,
    isCopyVisible: Boolean,
    moveSelection: Set<Identifier>?,
    actions: EventsPageActions,
    moveActions: EventsMoveActions,
    onBackClicked: () -> Unit,
    onEventsReordered: (UiEventGroup, List<UiGroupEvent>) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (group == null) {
        Box(modifier = modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.message_no_event_group_selected),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxHeight()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                group.events.isNotEmpty() -> ReorderableEventList(
                    events = group.events,
                    moveSelection = moveSelection,
                    onEventClicked = actions.onEventClicked,
                    onEventMoveToggled = moveActions.onEventToggled,
                    onEventsReordered = { events -> onEventsReordered(group, events) },
                    modifier = Modifier.fillMaxSize(),
                )

                scenarioHasEvents -> EventsEmptyContent(
                    icon = R.drawable.ic_action_click,
                    title = stringResource(R.string.message_empty_event_group_title),
                    description = stringResource(R.string.message_empty_event_group_desc),
                    modifier = Modifier.align(Alignment.Center),
                    isHorizontal = isTwoPanes,
                )

                else -> EventsEmptyContent(
                    icon = R.drawable.ic_warning,
                    title = stringResource(R.string.message_empty_scenario_events_title),
                    description = stringResource(R.string.message_empty_scenario_events_desc),
                    modifier = Modifier.align(Alignment.Center),
                    isWarning = true,
                    isHorizontal = isTwoPanes,
                )
            }

            if (moveSelection == null) {
                EventsFabs(
                    isTwoPanes = isTwoPanes,
                    isCopyVisible = isCopyVisible,
                    onCreateClicked = dropUnlessResumed { actions.onNewEventClicked(group.group) },
                    onCopyClicked = dropUnlessResumed { actions.onEventCopyClicked(group.group) },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(KlickrTheme.spacing.l),
                )
            }
        }

        EventGroupFooter(
            name = group.name,
            description = eventGroupDescription(group.eventsCount, group.isEnabledOnStart),
            moveSelectedCount = moveSelection?.size,
            onMoveEventsClick = moveActions.onMoveStart,
            onConfirmMoveClick = dropUnlessResumed(block = moveActions.onMoveConfirmed),
            onDiscardMoveClick = moveActions.onMoveDiscarded,
            onConfigClick = dropUnlessResumed { actions.onGroupConfigClicked(group.group) },
            onBackClick = if (isTwoPanes) null else onBackClicked,
        )
    }
}

@Composable
private fun ReorderableEventList(
    events: List<UiGroupEvent>,
    moveSelection: Set<Identifier>?,
    onEventClicked: (Event) -> Unit,
    onEventMoveToggled: (UiGroupEvent) -> Unit,
    onEventsReordered: (List<UiGroupEvent>) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Moved immediately while dragging, the scenario is only updated once the event is dropped
    var orderedEvents by remember(events) { mutableStateOf(events) }
    val reorderState = rememberReorderableLazyListState(
        onMove = { from, to -> orderedEvents = orderedEvents.toMutableList().apply { add(to, removeAt(from)) } },
        onMoveFinished = { onEventsReordered(orderedEvents) },
    )

    Box(modifier = modifier, propagateMinConstraints = true) {
        LazyColumn(
            modifier = Modifier.reorderableList(reorderState),
            state = reorderState.lazyListState,
            contentPadding = PaddingValues(bottom = ListBottomPaddingWithFab),
        ) {
            itemsIndexed(orderedEvents, key = { _, item -> item.event.id.listKey }) { index, item ->
                ReorderableItem(
                    state = reorderState,
                    key = item.event.id.listKey,
                    isReorderEnabled = moveSelection == null,
                ) { isDragged ->
                    Column {
                        EventListItem(
                            name = item.name,
                            conditionsCount = item.conditionsCountText,
                            actionsCount = item.actionsCountText,
                            isEnabledOnStart = item.isEnabledOnStart,
                            executionFlow = item.event.executionFlow,
                            cooldownMs = item.event.cooldownMs,
                            haveError = item.haveError,
                            onClick =
                                if (moveSelection != null) { { onEventMoveToggled(item) } }
                                else dropUnlessResumed { onEventClicked(item.event) },
                            modifier = monitoredEventModifier(index),
                            isReorderable = moveSelection == null,
                            trailingContent = {
                                if (moveSelection != null) {
                                    Checkbox(checked = item.event.id in moveSelection, onCheckedChange = null)
                                }
                            },
                        )
                        if (!isDragged && index < orderedEvents.lastIndex) HorizontalDivider()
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

/** Copy and create buttons of the events: stacked in portrait, side by side in landscape to save height. */
@Composable
private fun EventsFabs(
    isTwoPanes: Boolean,
    isCopyVisible: Boolean,
    onCreateClicked: () -> Unit,
    onCopyClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val createFab: @Composable () -> Unit = {
        PrimaryFab(
            icon = R.drawable.ds_ic_add,
            contentDescription = stringResource(R.string.content_desc_add_button),
            onClick = onCreateClicked,
            modifier = Modifier.tutorialMonitored(MonitoredViewType.SCENARIO_DIALOG_BUTTON_CREATE_EVENT),
        )
    }

    if (isTwoPanes) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            copyFab(isCopyVisible, onCopyClicked)?.invoke()
            createFab()
        }
    } else {
        FabColumn(modifier = modifier, secondary = copyFab(isCopyVisible, onCopyClicked), primary = createFab)
    }
}

private fun copyFab(isVisible: Boolean, onClick: () -> Unit): (@Composable () -> Unit)? =
    if (isVisible) {
        {
            SecondaryFab(
                icon = R.drawable.ds_ic_copy,
                contentDescription = stringResource(R.string.content_desc_copy_button),
                onClick = dropUnlessResumed(block = onClick),
            )
        }
    } else null

private fun monitoredEventModifier(index: Int): Modifier =
    MONITORED_EVENTS.getOrNull(index)
        ?.let { type -> Modifier.tutorialMonitored(type) }
        ?: Modifier

/** The key of a group in the groups LazyColumn, distinct from the keys of the events. */
private val Identifier.groupListKey: String
    get() = "group/$listKey"

/** The first events of the list, used by the tutorials. */
private val MONITORED_EVENTS = listOf(
    MonitoredViewType.SCENARIO_DIALOG_ITEM_FIRST_EVENT,
    MonitoredViewType.SCENARIO_DIALOG_ITEM_SECOND_EVENT,
    MonitoredViewType.SCENARIO_DIALOG_ITEM_THIRD_EVENT,
    MonitoredViewType.SCENARIO_DIALOG_ITEM_FOURTH_EVENT,
)

private const val GROUPS_PANE_WEIGHT = 0.4f
private const val GROUPS_ORDER_DESCRIPTION_KEY = "groups_order_description"

@ScreenPreviews
@Composable
private fun EventsContentPreview() {
    val groups = listOf(
        previewGroup(id = 1, name = "Login flow", eventsNames = listOf("Tap login", "Accept terms", "Skip intro")),
        previewGroup(id = 2, name = "Battle loop", eventsNames = listOf("Detect battle start", "Tap auto-attack")),
        previewGroup(id = 3, name = "Shop refresh", eventsNames = emptyList()),
    )

    KlickrTheme(dynamicColor = false) {
        Surface {
            ProvideDialogSizeClass {
                EventsContent(
                    uiState = EventsUiState(
                        groups = groups,
                        selectedGroup = groups[1],
                        scenarioHasEvents = true,
                        isCopyVisible = true,
                    ),
                    isTwoPanes = LocalDialogSizeClass.current.isTwoPanes,
                    actions = EventsPageActions(
                        onEventClicked = {},
                        onNewEventClicked = {},
                        onEventCopyClicked = {},
                        onNewGroupClicked = {},
                        onGroupCopyClicked = {},
                        onGroupConfigClicked = {},
                        onEventsMoveConfirmed = { _, _, _ -> },
                    ),
                    moveActions = EventsMoveActions(
                        onMoveStart = {},
                        onEventToggled = {},
                        onMoveConfirmed = {},
                        onMoveDiscarded = {},
                    ),
                    onGroupSelected = {},
                    onGroupsReordered = {},
                    onEventsReordered = { _, _ -> },
                )
            }
        }
    }
}

private fun previewGroup(id: Long, name: String, eventsNames: List<String>): UiEventGroup {
    val groupId = Identifier(id = id)
    val events = eventsNames.mapIndexed { index, eventName ->
        val event = Event(
            id = Identifier(id = id * 100 + index),
            groupId = groupId,
            name = eventName,
            enabledOnStart = index != 1,
            actions = emptyList(),
            conditions = emptyList(),
            executionFlow = EventExecutionFlow.BREAK_FRAME,
            cooldownMs = 0,
            priority = index,
        )
        UiGroupEvent(
            event = event,
            name = eventName,
            actionsCountText = "1",
            conditionsCountText = "2",
            isEnabledOnStart = event.enabledOnStart,
            haveError = false,
        )
    }

    return UiEventGroup(
        group = EventGroup(
            id = groupId,
            scenarioId = Identifier(id = 1L),
            name = name,
            enabledOnStart = true,
            priority = id.toInt(),
            events = events.map { it.event },
        ),
        name = name,
        eventsCount = events.size,
        isEnabledOnStart = true,
        haveError = false,
        events = events,
    )
}
