/*
 * Copyright (C) 2023 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.intent

import android.net.Uri

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters.pushWebBrowser

/**
 * Selects the action of an intent starting an activity. Push it over the current dialog, as the user goes back to it right after the
 * selection. The selection is applied when the dialog is closed.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param currentAction the action selected when the dialog is opened.
 * @param onActionSelected called with the selected action, empty if there is none, before closing the dialog.
 */
internal class IntentActionsSelectionDestination(
    val currentAction: String?,
    val onActionSelected: (String) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.INTENT_ACTIONS_SELECTION
}

@Composable
internal fun IntentActionsSelectionScreen(
    backStack: OverlayBackStack,
    destination: IntentActionsSelectionDestination,
    viewModel: IntentActionsSelectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = {
        destination.onActionSelected(viewModel.getSelectedAction())
        backStack.popUpTo(inclusive = true) { it === destination }
    }

    BackHandler(onBack = close)

    IntentActionsSelectionDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onActionCheckedChange = viewModel::setActionState,
        onActionHelpClicked = { uri -> backStack.pushWebBrowser(uri) },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun IntentActionsSelectionDialog(
    uiState: IntentActionsSelectionUiState?,
    onDismissClicked: () -> Unit,
    onActionCheckedChange: (action: String, isSelected: Boolean) -> Unit,
    onActionHelpClicked: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_intent_actions),
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@DialogScaffold
        }

        Box(propagateMinConstraints = true) {
            val listState = rememberLazyListState()
            LazyColumn(state = listState) {
                // Some actions are aliases sharing the same value (ex: ACTION_DEFAULT and ACTION_VIEW), only names are unique.
                itemsIndexed(uiState.items, key = { _, item -> item.name }) { index, item ->
                    Column {
                        if (index > 0) HorizontalDivider()
                        IntentActionListItem(
                            item = item,
                            onCheckedChange = { isSelected -> onActionCheckedChange(item.value, isSelected) },
                            onHelpClicked = { onActionHelpClicked(item.helpUri) },
                        )
                    }
                }
            }

            FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
        }
    }
}

@Composable
private fun IntentActionListItem(
    item: IntentActionUiItem,
    onCheckedChange: (Boolean) -> Unit,
    onHelpClicked: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
            .toggleable(value = item.isSelected, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(horizontal = KlickrTheme.spacing.l),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.name,
            modifier = Modifier.weight(1f),
            style = KlickrTheme.typography.listItemTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        ActionIconButton(
            icon = R.drawable.ds_ic_help,
            contentDescription = stringResource(R.string.content_desc_help),
            onClick = onHelpClicked,
        )
        // The row handles the toggle: without onCheckedChange, the checkbox doesn't reserve a minimum touch target size.
        Checkbox(checked = item.isSelected, onCheckedChange = null)
    }
}

@ScreenPreviews
@Composable
private fun IntentActionsSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        IntentActionsSelectionDialog(
            uiState = IntentActionsSelectionUiState(
                items = listOf(
                    IntentActionUiItem(
                        value = "android.intent.action.BATTERY_LOW",
                        name = "BATTERY LOW",
                        helpUri = "https://developer.android.com".toUri(),
                        isSelected = true,
                    ),
                    IntentActionUiItem(
                        value = "android.intent.action.SCREEN_ON",
                        name = "SCREEN ON",
                        helpUri = "https://developer.android.com".toUri(),
                        isSelected = false,
                    ),
                    IntentActionUiItem(
                        value = "android.intent.action.MY_PACKAGE_UNSUSPENDED",
                        name = "MY PACKAGE UNSUSPENDED WITH A VERY LONG NAME",
                        helpUri = "https://developer.android.com".toUri(),
                        isSelected = false,
                    ),
                ),
            ),
            onDismissClicked = {},
            onActionCheckedChange = { _, _ -> },
            onActionHelpClicked = {},
        )
    }
}
