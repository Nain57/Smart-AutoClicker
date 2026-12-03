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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.flags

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
 * Selects the flags of an intent. Push it over the current dialog, as the user goes back to it right after the
 * selection. The selection is applied when the dialog is closed.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param currentFlags the flags selected when the dialog is opened.
 * @param startActivityFlags true to select flags for starting an activity, false for sending a broadcast.
 * @param onFlagsSelected called with the selected flags, before closing the dialog.
 */
internal class FlagsSelectionDestination(
    val currentFlags: Int,
    val startActivityFlags: Boolean,
    val onFlagsSelected: (Int) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.FLAGS_SELECTION
}

@Composable
internal fun FlagsSelectionScreen(
    backStack: OverlayBackStack,
    destination: FlagsSelectionDestination,
    viewModel: FlagsSelectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = {
        destination.onFlagsSelected(viewModel.getSelectedFlags())
        backStack.popUpTo(inclusive = true) { it === destination }
    }

    BackHandler(onBack = close)

    FlagsSelectionDialog(
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onFlagCheckedChange = viewModel::setFlagState,
        onFlagHelpClicked = { uri -> backStack.pushWebBrowser(uri) },
    )
}

/** @param uiState the state of the dialog, null while it is loading. */
@Composable
internal fun FlagsSelectionDialog(
    uiState: FlagsSelectionUiState?,
    onDismissClicked: () -> Unit,
    onFlagCheckedChange: (flag: Int, isSelected: Boolean) -> Unit,
    onFlagHelpClicked: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_intent_flags),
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
                itemsIndexed(uiState.items, key = { _, item -> item.name }) { index, item ->
                    Column {
                        if (index > 0) HorizontalDivider()
                        FlagListItem(
                            item = item,
                            onCheckedChange = { isSelected -> onFlagCheckedChange(item.value, isSelected) },
                            onHelpClicked = { onFlagHelpClicked(item.helpUri) },
                        )
                    }
                }
            }

            FastScroller(state = rememberFastScrollerState(listState), modifier = Modifier.matchParentSize())
        }
    }
}

@Composable
private fun FlagListItem(
    item: FlagUiItem,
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
private fun FlagsSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        FlagsSelectionDialog(
            uiState = FlagsSelectionUiState(
                items = listOf(
                    FlagUiItem(
                        value = 1,
                        name = "ACTIVITY CLEAR TOP",
                        helpUri = "https://developer.android.com".toUri(),
                        isSelected = true,
                    ),
                    FlagUiItem(
                        value = 2,
                        name = "ACTIVITY NEW TASK",
                        helpUri = "https://developer.android.com".toUri(),
                        isSelected = false,
                    ),
                    FlagUiItem(
                        value = 4,
                        name = "GRANT PERSISTABLE URI PERMISSION WITH A VERY LONG NAME",
                        helpUri = "https://developer.android.com".toUri(),
                        isSelected = false,
                    ),
                ),
            ),
            onDismissClicked = {},
            onFlagCheckedChange = { _, _ -> },
            onFlagHelpClicked = {},
        )
    }
}
