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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ChoiceCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ChoiceListItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ListHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * Selects the type of a new condition, either a screen or a trigger one. Push it over the current dialog, if any.
 *
 * The overlay windows are not restored after a process death, holding the callbacks in the destination is safe.
 *
 * @param onTypeSelected called with the selected screen condition type, once the dialog is closed: it can
 * navigate to the next destination.
 */
internal class ConditionTypeSelectionDestination(
    val onTypeSelected: (ConditionType) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.SCREEN_CONDITION_TYPE_SELECTION
}

@Composable
internal fun ConditionTypeSelectionScreen(
    backStack: OverlayBackStack,
    destination: ConditionTypeSelectionDestination,
) {
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    ConditionTypeSelectionDialog(
        onDismissClicked = dropUnlessResumed(block = close),
        onTypeClicked = { type ->
            close()
            destination.onTypeSelected(type)
        },
    )
}

@Composable
internal fun ConditionTypeSelectionDialog(
    onDismissClicked: () -> Unit,
    onTypeClicked: (ConditionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTwoPanes = LocalDialogSizeClass.current.isTwoPanes

    DialogScaffold(
        title = stringResource(R.string.dialog_title_screen_condition_type),
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            ConditionTypeSection(
                header = stringResource(R.string.list_header_screen_condition_types),
                types = ScreenConditionType.entries,
                isCards = isTwoPanes,
                onTypeClicked = onTypeClicked,
            )
            ConditionTypeSection(
                header = stringResource(R.string.list_header_trigger_condition_types),
                types = TriggerConditionType.entries,
                isCards = isTwoPanes,
                onTypeClicked = onTypeClicked,
            )
        }
    }
}

@Composable
private fun ConditionTypeSection(
    header: String,
    types: List<ConditionType>,
    isCards: Boolean,
    onTypeClicked: (ConditionType) -> Unit,
) {
    ListHeader(title = header)

    if (isCards) {
        ConditionTypeGrid(types = types, onTypeClicked = onTypeClicked)
    } else {
        types.forEachIndexed { index, type ->
            if (index > 0) HorizontalDivider()
            ConditionTypeChoice(type = type, isCard = false, onTypeClicked = onTypeClicked)
        }
    }
}

/** The choices as cards, the cards of a row having the height of the tallest one. */
@Composable
private fun ConditionTypeGrid(
    types: List<ConditionType>,
    onTypeClicked: (ConditionType) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.padding(KlickrTheme.spacing.l)) {
        val spacing = KlickrTheme.spacing.m
        val columnCount = ((maxWidth + spacing) / (ConditionTypeCardMinWidth + spacing)).toInt().coerceAtLeast(1)

        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            types.chunked(columnCount).forEach { rowTypes ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    rowTypes.forEach { type ->
                        ConditionTypeChoice(
                            type = type,
                            isCard = true,
                            onTypeClicked = onTypeClicked,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    // Keeps the cards of an incomplete last row aligned with the columns
                    repeat(columnCount - rowTypes.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ConditionTypeChoice(
    type: ConditionType,
    isCard: Boolean,
    onTypeClicked: (ConditionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(type.title)
    val description = stringResource(type.description)
    val onClick = dropUnlessResumed { onTypeClicked(type) }
    val choiceModifier = modifier.tutorialMonitored(type.monitoredViewType)
    val icon: @Composable () -> Unit = { Icon(painterResource(type.icon), contentDescription = null) }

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

private val ConditionTypeCardMinWidth = 160.dp

@ScreenPreviews
@Composable
private fun ConditionTypeSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            ConditionTypeSelectionDialog(
                onDismissClicked = {},
                onTypeClicked = {},
            )
        }
    }
}
