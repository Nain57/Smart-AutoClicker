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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.areaselector

import android.graphics.Rect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAndroidRect
import androidx.compose.ui.graphics.toComposeRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButtonColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuSurface
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.navigation.getTutorialNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.compose.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.selector.AreaSelectorScreenOverlay
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.selector.rememberAreaSelectorState
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.feature.smart.config.R

/**
 * Selects the detection area of the edited screen condition. The condition edition must be started before pushing it.
 *
 * The overlay windows are not restored after a process death, holding [onAreaSelected] in the destination is safe.
 *
 * @param helpTip the tip explaining the detection area, shown by the help button. Null to hide it.
 * @param onAreaSelected called with the selected area, in screen positions, before closing the menu.
 */
internal class ConditionAreaSelectorDestination(
    val helpTip: Tip?,
    val onAreaSelected: (Rect) -> Unit,
) : MenuDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.CONDITION_AREA_SELECTOR_MENU
}

@Composable
internal fun ConditionAreaSelectorScreen(
    backStack: OverlayBackStack,
    destination: ConditionAreaSelectorDestination,
    viewModel: ConditionAreaSelectorViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var isSelectorVisible by rememberSaveable { mutableStateOf(true) }

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }
    val selectorState = uiState?.let { state ->
        rememberAreaSelectorState(
            initialArea = state.initialArea.toComposeRect(),
            minimalSize = Size(state.minimalArea.width().toFloat(), state.minimalArea.height().toFloat()),
        )
    }

    ConditionAreaSelectorMenu(
        isConfirmEnabled = selectorState != null,
        isSelectorVisible = isSelectorVisible,
        isHelpVisible = destination.helpTip != null,
        onConfirmClicked = dropUnlessResumed {
            selectorState?.let { destination.onAreaSelected(it.selectedArea.toAndroidRect()) }
            close()
        },
        onCancelClicked = dropUnlessResumed(block = close),
        onToggleSelectorVisibilityClicked = { isSelectorVisible = !isSelectorVisible },
        onHelpClicked = dropUnlessResumed {
            destination.helpTip?.let { tip -> context.getTutorialNavigator().pushTip(backStack, tip) }
        },
    )

    selectorState?.let { state ->
        AreaSelectorScreenOverlay(state = state, visible = isSelectorVisible)
    }
}

@Composable
internal fun ConditionAreaSelectorMenu(
    isConfirmEnabled: Boolean,
    isSelectorVisible: Boolean,
    isHelpVisible: Boolean,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    onToggleSelectorVisibilityClicked: () -> Unit,
    onHelpClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayMenuSurface(modifier = modifier) {
        OverlayMenuButtonColumn {
            OverlayMenuButton(
                icon = R.drawable.ic_confirm,
                contentDescription = stringResource(R.string.content_desc_confirm),
                enabled = isConfirmEnabled,
                onClick = onConfirmClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ic_cancel,
                contentDescription = stringResource(R.string.content_desc_go_back),
                onClick = onCancelClicked,
            )
            OverlayMenuButton(
                icon = if (isSelectorVisible) R.drawable.ic_visible_on else R.drawable.ic_visible_off,
                contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                onClick = onToggleSelectorVisibilityClicked,
            )
            if (isHelpVisible) {
                OverlayMenuButton(
                    icon = R.drawable.ic_help,
                    contentDescription = stringResource(R.string.content_desc_help),
                    onClick = onHelpClicked,
                )
            }
            OverlayMenuMoveButton(
                icon = R.drawable.ic_move,
                contentDescription = stringResource(R.string.content_desc_move_menu),
            )
        }
    }
}


@ComponentPreviews
@Composable
private fun ConditionAreaSelectorMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            ConditionAreaSelectorMenu(
                isConfirmEnabled = true,
                isSelectorVisible = true,
                isHelpVisible = true,
                onConfirmClicked = {},
                onCancelClicked = {},
                onToggleSelectorVisibilityClicked = {},
                onHelpClicked = {},
            )
        }
    }
}
