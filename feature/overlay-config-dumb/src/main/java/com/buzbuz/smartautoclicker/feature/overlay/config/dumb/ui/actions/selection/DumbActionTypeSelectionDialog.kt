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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ChoiceDialog
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ChoiceListItem
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R

/**
 * Selects the type of a new dumb action, or the copy of an existing one. Push it over the current dialog or menu.
 *
 * The overlay windows are not restored after a process death, holding the callbacks in the destination is safe.
 * Both are called once the dialog is closed: they can navigate to the next destination.
 *
 * @param onTypeSelected called with the selected type.
 * @param onCopySelected called when the copy is selected. Null to not propose the copy.
 */
internal class DumbActionTypeSelectionDestination(
    val onTypeSelected: (DumbActionType) -> Unit,
    val onCopySelected: (() -> Unit)? = null,
) : DialogDestination

@Composable
internal fun DumbActionTypeSelectionScreen(
    backStack: OverlayBackStack,
    destination: DumbActionTypeSelectionDestination,
) {
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    DumbActionTypeSelectionDialog(
        isCopyVisible = destination.onCopySelected != null,
        onDismissClicked = dropUnlessResumed(block = close),
        onCopyClicked = {
            close()
            destination.onCopySelected?.invoke()
        },
        onTypeClicked = { type ->
            close()
            destination.onTypeSelected(type)
        },
    )
}

@Composable
internal fun DumbActionTypeSelectionDialog(
    isCopyVisible: Boolean,
    onDismissClicked: () -> Unit,
    onCopyClicked: () -> Unit,
    onTypeClicked: (DumbActionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Null is the copy choice
    val choices: List<DumbActionType?> =
        if (isCopyVisible) listOf(null) + DumbActionType.entries
        else DumbActionType.entries

    ChoiceDialog(
        title = stringResource(R.string.dialog_overlay_title_dumb_action_type),
        choices = choices,
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) { type ->
        ChoiceListItem(
            title = stringResource(type?.title ?: R.string.item_title_dumb_action_copy),
            description = stringResource(type?.description ?: R.string.item_desc_dumb_action_copy),
            onClick =
                if (type == null) dropUnlessResumed(block = onCopyClicked)
                else dropUnlessResumed { onTypeClicked(type) },
            icon = { Icon(painterResource(type?.icon ?: R.drawable.ds_ic_copy), contentDescription = null) },
        )
    }
}

@ScreenPreviews
@Composable
private fun DumbActionTypeSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        DumbActionTypeSelectionDialog(
            isCopyVisible = true,
            onDismissClicked = {},
            onCopyClicked = {},
            onTypeClicked = {},
        )
    }
}
