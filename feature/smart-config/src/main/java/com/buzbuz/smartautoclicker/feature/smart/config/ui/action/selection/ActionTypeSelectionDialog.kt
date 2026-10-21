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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.selection

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ChoiceDialog
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ChoiceListItem
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.feature.smart.config.R

/**
 * Selects the type of a new action, or the copy of an existing one. Push it over the current dialog or menu.
 *
 * The overlay windows are not restored after a process death, holding the callbacks in the destination is safe.
 * Both are called once the dialog is closed: they can navigate to the next destination.
 *
 * @param onTypeSelected called with the selected type.
 * @param onCopySelected called when the copy is selected. Null to not propose the copy.
 */
internal class ActionTypeSelectionDestination(
    val onTypeSelected: (ActionType) -> Unit,
    val onCopySelected: (() -> Unit)? = null,
) : DialogDestination

@Composable
internal fun ActionTypeSelectionScreen(
    backStack: OverlayBackStack,
    destination: ActionTypeSelectionDestination,
) {
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    ActionTypeSelectionDialog(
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
internal fun ActionTypeSelectionDialog(
    isCopyVisible: Boolean,
    onDismissClicked: () -> Unit,
    onCopyClicked: () -> Unit,
    onTypeClicked: (ActionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Null is the copy choice
    val choices: List<ActionType?> =
        if (isCopyVisible) listOf(null) + ActionType.entries
        else ActionType.entries

    ChoiceDialog(
        title = stringResource(R.string.dialog_title_action_type),
        choices = choices,
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) { type ->
        if (type == null) {
            ChoiceListItem(
                title = stringResource(R.string.item_copy_title),
                description = stringResource(R.string.item_copy_desc),
                onClick = dropUnlessResumed(block = onCopyClicked),
                icon = { Icon(painterResource(R.drawable.ic_copy), contentDescription = null) },
            )
        } else {
            ChoiceListItem(
                title = stringResource(type.title),
                description = stringResource(type.description),
                onClick = dropUnlessResumed { onTypeClicked(type) },
                modifier = type.monitoredViewType?.let(Modifier::tutorialMonitored) ?: Modifier,
                icon = { Icon(painterResource(type.icon), contentDescription = null) },
            )
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ActionTypeSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ActionTypeSelectionDialog(
            isCopyVisible = true,
            onDismissClicked = {},
            onCopyClicked = {},
            onTypeClicked = {},
        )
    }
}
