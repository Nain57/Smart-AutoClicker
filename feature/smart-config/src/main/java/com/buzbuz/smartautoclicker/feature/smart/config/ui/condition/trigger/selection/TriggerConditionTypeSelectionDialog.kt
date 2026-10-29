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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.trigger.selection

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
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.feature.smart.config.R

/**
 * Selects the type of a new trigger condition. Push it over the current dialog.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param onTypeSelected called with the selected type, once the dialog is closed: it can navigate to the next
 * destination.
 */
internal class TriggerConditionTypeSelectionDestination(
    val onTypeSelected: (TriggerConditionType) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.TRIGGER_CONDITION_TYPE_SELECTION
}

@Composable
internal fun TriggerConditionTypeSelectionScreen(
    backStack: OverlayBackStack,
    destination: TriggerConditionTypeSelectionDestination,
) {
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    TriggerConditionTypeSelectionDialog(
        onDismissClicked = dropUnlessResumed(block = close),
        onTypeClicked = { type ->
            close()
            destination.onTypeSelected(type)
        },
    )
}

@Composable
internal fun TriggerConditionTypeSelectionDialog(
    onDismissClicked: () -> Unit,
    onTypeClicked: (TriggerConditionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceDialog(
        title = stringResource(R.string.dialog_title_trigger_condition_type),
        choices = TriggerConditionType.entries,
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) { type ->
        ChoiceListItem(
            title = stringResource(type.title),
            description = stringResource(type.description),
            onClick = dropUnlessResumed { onTypeClicked(type) },
            modifier = Modifier.tutorialMonitored(type.monitoredViewType),
            icon = { Icon(painterResource(type.icon), contentDescription = null) },
        )
    }
}

@ScreenPreviews
@Composable
private fun TriggerConditionTypeSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        TriggerConditionTypeSelectionDialog(
            onDismissClicked = {},
            onTypeClicked = {},
        )
    }
}
