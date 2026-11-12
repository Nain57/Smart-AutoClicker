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
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ChoiceListItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ListHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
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
    DialogScaffold(
        title = stringResource(R.string.dialog_title_screen_condition_type),
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            ListHeader(title = stringResource(R.string.list_header_screen_condition_types))
            ScreenConditionType.entries.forEachIndexed { index, type ->
                if (index > 0) HorizontalDivider()
                ConditionTypeItem(
                    title = type.title,
                    description = type.description,
                    icon = type.icon,
                    monitoredViewType = type.monitoredViewType,
                    onClick = dropUnlessResumed { onTypeClicked(type) },
                )
            }

            ListHeader(title = stringResource(R.string.list_header_trigger_condition_types))
            TriggerConditionType.entries.forEachIndexed { index, type ->
                if (index > 0) HorizontalDivider()
                ConditionTypeItem(
                    title = type.title,
                    description = type.description,
                    icon = type.icon,
                    monitoredViewType = type.monitoredViewType,
                    onClick = dropUnlessResumed { onTypeClicked(type) },
                )
            }
        }
    }
}

@Composable
private fun ConditionTypeItem(
    @StringRes title: Int,
    @StringRes description: Int,
    @DrawableRes icon: Int,
    monitoredViewType: MonitoredViewType,
    onClick: () -> Unit,
) {
    ChoiceListItem(
        title = stringResource(title),
        description = stringResource(description),
        onClick = onClick,
        modifier = Modifier.tutorialMonitored(monitoredViewType),
        icon = { Icon(painterResource(icon), contentDescription = null) },
    )
}

@ScreenPreviews
@Composable
private fun ConditionTypeSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ConditionTypeSelectionDialog(
            onDismissClicked = {},
            onTypeClicked = {},
        )
    }
}
