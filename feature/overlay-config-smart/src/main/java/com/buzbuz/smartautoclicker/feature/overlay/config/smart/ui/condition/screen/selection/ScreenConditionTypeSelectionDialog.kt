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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.selection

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
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * Selects the type of a new screen condition. Push it over the current dialog, if any.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param onTypeSelected called with the selected type, once the dialog is closed: it can navigate to the next
 * destination.
 */
internal class ScreenConditionTypeSelectionDestination(
    val onTypeSelected: (ScreenConditionType) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.SCREEN_CONDITION_TYPE_SELECTION
}

@Composable
internal fun ScreenConditionTypeSelectionScreen(
    backStack: OverlayBackStack,
    destination: ScreenConditionTypeSelectionDestination,
) {
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    ScreenConditionTypeSelectionDialog(
        onDismissClicked = dropUnlessResumed(block = close),
        onTypeClicked = { type ->
            close()
            destination.onTypeSelected(type)
        },
    )
}

@Composable
internal fun ScreenConditionTypeSelectionDialog(
    onDismissClicked: () -> Unit,
    onTypeClicked: (ScreenConditionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceDialog(
        title = stringResource(R.string.dialog_title_screen_condition_type),
        choices = ScreenConditionType.entries,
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
private fun ScreenConditionTypeSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ScreenConditionTypeSelectionDialog(
            onDismissClicked = {},
            onTypeClicked = {},
        )
    }
}
