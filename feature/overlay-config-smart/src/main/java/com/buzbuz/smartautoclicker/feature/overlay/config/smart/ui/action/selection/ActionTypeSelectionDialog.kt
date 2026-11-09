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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ChoiceCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ChoiceDialog
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ChoiceListItem
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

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
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.ACTION_TYPE_SELECTION
}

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
    val title = stringResource(R.string.dialog_title_action_type)

    if (LocalDialogSizeClass.current.isTwoPanes) {
        DialogScaffold(title = title, onDismissClick = onDismissClicked, modifier = modifier) {
            ActionTypeGrid(choices = choices, onCopyClicked = onCopyClicked, onTypeClicked = onTypeClicked)
        }
    } else {
        ChoiceDialog(
            title = title,
            choices = choices,
            onDismissClick = onDismissClicked,
            modifier = modifier,
        ) { type ->
            ActionTypeChoice(
                type = type,
                isCard = false,
                onCopyClicked = onCopyClicked,
                onTypeClicked = onTypeClicked,
            )
        }
    }
}

/** The choices as cards, the cards of a row having the height of the tallest one. */
@Composable
private fun ActionTypeGrid(
    choices: List<ActionType?>,
    onCopyClicked: () -> Unit,
    onTypeClicked: (ActionType) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(KlickrTheme.spacing.l),
    ) {
        val spacing = KlickrTheme.spacing.m
        val columnCount = ((maxWidth + spacing) / (ActionTypeCardMinWidth + spacing)).toInt().coerceAtLeast(1)

        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            choices.chunked(columnCount).forEach { rowChoices ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    rowChoices.forEach { type ->
                        ActionTypeChoice(
                            type = type,
                            isCard = true,
                            onCopyClicked = onCopyClicked,
                            onTypeClicked = onTypeClicked,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    // Keeps the cards of an incomplete last row aligned with the columns
                    repeat(columnCount - rowChoices.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** @param type the action type of the choice, null for the copy. */
@Composable
private fun ActionTypeChoice(
    type: ActionType?,
    isCard: Boolean,
    onCopyClicked: () -> Unit,
    onTypeClicked: (ActionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(type?.title ?: R.string.item_copy_title)
    val description = stringResource(type?.description ?: R.string.item_copy_desc)
    val onClick =
        if (type == null) dropUnlessResumed(block = onCopyClicked)
        else dropUnlessResumed { onTypeClicked(type) }
    val choiceModifier = type?.monitoredViewType?.let(modifier::tutorialMonitored) ?: modifier
    val icon: @Composable () -> Unit = {
        Icon(painterResource(type?.icon ?: R.drawable.ds_ic_copy), contentDescription = null)
    }

    if (isCard) {
        ChoiceCard(
            title = title,
            description = description,
            onClick = onClick,
            modifier = choiceModifier,
            icon = icon,
        )
    } else {
        ChoiceListItem(
            title = title,
            description = description,
            onClick = onClick,
            modifier = choiceModifier,
            icon = icon,
        )
    }
}

private val ActionTypeCardMinWidth = 160.dp

@ScreenPreviews
@Composable
private fun ActionTypeSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            ActionTypeSelectionDialog(
                isCopyVisible = true,
                onDismissClicked = {},
                onCopyClicked = {},
                onTypeClicked = {},
            )
        }
    }
}
