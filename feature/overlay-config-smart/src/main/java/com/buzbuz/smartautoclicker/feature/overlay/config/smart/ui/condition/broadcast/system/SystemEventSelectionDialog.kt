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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.system

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SearchDialogTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ListHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcastCategory
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toShortActionName

/**
 * Selects an event sent by the Android system. Push it over the current dialog, as the user goes back to it right after
 * the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param currentAction the action of the event selected when the dialog is opened.
 * @param onEventSelected called with the selected event, before closing the dialog.
 */
internal class SystemEventSelectionDestination(
    val currentAction: String?,
    val onEventSelected: (SystemBroadcast) -> Unit,
) : DialogDestination

@Composable
internal fun SystemEventSelectionScreen(
    backStack: OverlayBackStack,
    destination: SystemEventSelectionDestination,
    viewModel: SystemEventSelectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    SystemEventSelectionDialog(
        uiState = uiState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onDismissClicked = dropUnlessResumed(block = close),
        onCategorySelected = viewModel::setCategory,
        onEventClicked = { event ->
            destination.onEventSelected(event)
            close()
        },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun SystemEventSelectionDialog(
    uiState: SystemEventSelectionUiState?,
    onSearchQueryChange: (String) -> Unit,
    onDismissClicked: () -> Unit,
    onCategorySelected: (SystemBroadcastCategory?) -> Unit,
    onEventClicked: (SystemBroadcast) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        topBar = {
            SearchDialogTopBar(
                title = stringResource(R.string.dialog_title_system_event),
                searchHint = stringResource(R.string.search_view_hint_system_event),
                onSearchQueryChange = onSearchQueryChange,
                onDismissClick = onDismissClicked,
            )
        },
        modifier = modifier,
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@DialogScaffold
        }

        // Always full, the chips must not move when the list changes
        Column(modifier = Modifier.fillMaxSize()) {
            CategoryChips(
                categories = uiState.categories,
                selectedCategory = uiState.selectedCategory,
                onCategorySelected = onCategorySelected,
            )

            if (uiState.groups.isEmpty()) {
                EmptyListContent(
                    title = stringResource(R.string.message_empty_system_event),
                    modifier = Modifier.weight(1f),
                )
            } else {
                SystemEventList(
                    groups = uiState.groups,
                    selectedEvent = uiState.selectedEvent,
                    onEventClicked = onEventClicked,
                )
            }
        }
    }
}

@Composable
private fun CategoryChips(
    categories: List<SystemBroadcastCategory>,
    selectedCategory: SystemBroadcastCategory?,
    onCategorySelected: (SystemBroadcastCategory?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = KlickrTheme.spacing.l),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
    ) {
        (listOf(null) + categories).forEach { category ->
            FilterChip(
                selected = category == selectedCategory,
                onClick = { onCategorySelected(category) },
                label = { Text(text = stringResource(category?.nameRes ?: R.string.chip_system_event_category_all)) },
            )
        }
    }
}

@Composable
private fun SystemEventList(
    groups: List<SystemEventGroup>,
    selectedEvent: SystemBroadcast?,
    onEventClicked: (SystemBroadcast) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(bottom = KlickrTheme.spacing.s)) {
        groups.forEach { group ->
            item(key = group.category) {
                ListHeader(title = stringResource(group.category.nameRes))
            }

            itemsIndexed(group.events, key = { _, event -> event }) { index, event ->
                Column {
                    if (index > 0) HorizontalDivider()
                    SystemEventListItem(
                        event = event,
                        isSelected = event == selectedEvent,
                        onClick = { onEventClicked(event) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemEventListItem(
    event: SystemBroadcast,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val contentColor =
        if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
        else MaterialTheme.colorScheme.onSurface
    val descriptionColor =
        if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.s),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(event.nameRes),
                style = KlickrTheme.typography.listItemTitle,
                color = contentColor,
            )
            Text(
                text = event.action.toShortActionName(),
                style = MaterialTheme.typography.bodySmall,
                color = descriptionColor,
            )
        }

        if (isSelected) {
            Icon(
                painter = painterResource(R.drawable.ds_ic_confirm),
                contentDescription = null,
                tint = contentColor,
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun SystemEventSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        SystemEventSelectionDialog(
            uiState = SystemEventSelectionUiState(
                categories = SystemBroadcastCategory.entries,
                selectedCategory = null,
                groups = SystemBroadcast.getAvailable()
                    .groupBy { event -> event.category }
                    .map { (category, events) -> SystemEventGroup(category, events) },
                selectedEvent = SystemBroadcast.SCREEN_OFF,
            ),
            onSearchQueryChange = {},
            onDismissClicked = {},
            onCategorySelected = {},
            onEventClicked = {},
        )
    }
}
