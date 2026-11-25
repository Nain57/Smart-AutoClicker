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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.component

import android.content.ComponentName

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.applications.ApplicationSelectionDialog
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.applications.ApplicationSelectionViewModel

/**
 * Selects an activity visible on the Android launcher. Push it over the current dialog, as the user goes back to it
 * right after the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param onComponentSelected called with the component name of the selected activity, before closing the dialog.
 */
internal class ComponentSelectionDestination(
    val onComponentSelected: (ComponentName) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.COMPONENT_SELECTION
}

@Composable
internal fun ComponentSelectionScreen(
    backStack: OverlayBackStack,
    destination: ComponentSelectionDestination,
    viewModel: ApplicationSelectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    ApplicationSelectionDialog(
        title = stringResource(R.string.dialog_title_intent_component_name),
        uiState = uiState,
        onDismissClicked = dropUnlessResumed(block = close),
        onApplicationClicked = { componentName ->
            destination.onComponentSelected(componentName)
            close()
        },
    )
}
