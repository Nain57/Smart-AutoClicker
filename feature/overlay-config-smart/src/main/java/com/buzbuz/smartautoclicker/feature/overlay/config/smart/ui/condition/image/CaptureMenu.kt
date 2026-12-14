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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.image

import android.graphics.Bitmap
import android.widget.Toast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toAndroidRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButtonColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuSurface
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.getTutorialNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.ui.composable.selector.ImageSelectorScreenOverlay
import com.buzbuz.smartautoclicker.core.ui.composable.selector.rememberImageSelectorState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * Captures the screen, and creates an image condition from the part of the capture selected by the user. The event
 * edition must be started before pushing it.
 *
 * The overlay windows are not restored after a process death, holding [onConditionCreated] in the destination is
 * safe.
 *
 * @param onConditionCreated called with the created condition, once the menu is closed.
 */
internal class CaptureDestination(
    val onConditionCreated: (ScreenCondition.Image) -> Unit,
) : MenuDestination, TutorialMonitoredDestination {
    override val menuPositionKey: String = "SmartImageCapture"
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.CAPTURE_MENU
}

@Composable
internal fun CaptureScreen(
    backStack: OverlayBackStack,
    destination: CaptureDestination,
    viewModel: CaptureViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    when (val state = uiState) {
        is CaptureUiState.ScreenSelection -> {
            if (state.isCaptureFailed) LaunchedEffect(state) {
                Toast.makeText(context, R.string.toast_capture_failed, Toast.LENGTH_LONG).show()
                viewModel.onCaptureFailureShown()
            }

            CaptureMenu(
                isScreenSelection = true,
                isEnabled = true,
                isConfirmEnabled = true,
                isSelectorVisible = false,
                onConfirmClicked = dropUnlessResumed(block = viewModel::captureScreen),
                onCancelClicked = dropUnlessResumed(block = close),
                onToggleSelectorVisibilityClicked = {},
                onHelpClicked = {},
            )
        }

        // The menu is not displayed, to be absent from the capture
        CaptureUiState.Capturing -> Unit

        is CaptureUiState.AreaSelection -> CaptureAreaSelection(
            screenshot = state.screenshot,
            isSaving = state.isSaving,
            onAreaSelected = { area -> viewModel.createImageCondition(context, area.toAndroidRect()) },
            onCancelClicked = viewModel::cancelAreaSelection,
            onHelpClicked = { context.getTutorialNavigator().pushTip(backStack, Tip.IMAGE_CAPTURE) },
        )

        is CaptureUiState.Created -> LaunchedEffect(state) {
            close()
            destination.onConditionCreated(state.condition)
        }
    }
}

@Composable
private fun CaptureAreaSelection(
    screenshot: Bitmap,
    isSaving: Boolean,
    onAreaSelected: (IntRect) -> Unit,
    onCancelClicked: () -> Unit,
    onHelpClicked: () -> Unit,
) {
    val capture = remember(screenshot) { screenshot.asImageBitmap() }
    val selectorState = rememberImageSelectorState(IntSize(capture.width, capture.height))
    var isSelectorVisible by rememberSaveable(selectorState) { mutableStateOf(true) }

    CaptureMenu(
        isScreenSelection = false,
        isEnabled = !isSaving,
        isConfirmEnabled = selectorState.isSelectionValid,
        isSelectorVisible = isSelectorVisible,
        onConfirmClicked = dropUnlessResumed { selectorState.getSelectedCaptureArea()?.let(onAreaSelected) },
        onCancelClicked = dropUnlessResumed(block = onCancelClicked),
        onToggleSelectorVisibilityClicked = { isSelectorVisible = !isSelectorVisible },
        onHelpClicked = dropUnlessResumed(block = onHelpClicked),
    )

    ImageSelectorScreenOverlay(state = selectorState, capture = capture, visible = isSelectorVisible)
}

/**
 * @param isScreenSelection true while the user is selecting the screen to capture, false once it is captured.
 * @param isEnabled false to disable all the buttons, except the move one.
 */
@Composable
internal fun CaptureMenu(
    isScreenSelection: Boolean,
    isEnabled: Boolean,
    isConfirmEnabled: Boolean,
    isSelectorVisible: Boolean,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    onToggleSelectorVisibilityClicked: () -> Unit,
    onHelpClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayMenuSurface(modifier = modifier) {
        OverlayMenuButtonColumn {
            OverlayMenuButton(
                icon = if (isScreenSelection) R.drawable.ic_capture else R.drawable.ds_ic_confirm,
                contentDescription =
                    if (isScreenSelection) stringResource(R.string.item_header_button_capture)
                    else stringResource(R.string.content_desc_confirm),
                enabled = isEnabled && isConfirmEnabled,
                onClick = onConfirmClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ds_ic_cancel,
                contentDescription = stringResource(R.string.content_desc_go_back),
                enabled = isEnabled,
                onClick = onCancelClicked,
            )
            if (!isScreenSelection) {
                OverlayMenuButton(
                    icon = if (isSelectorVisible) R.drawable.ds_ic_visible_on else R.drawable.ds_ic_visible_off,
                    contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                    enabled = isEnabled,
                    onClick = onToggleSelectorVisibilityClicked,
                )
                OverlayMenuButton(
                    icon = R.drawable.ds_ic_help,
                    contentDescription = stringResource(R.string.content_desc_help),
                    enabled = isEnabled,
                    onClick = onHelpClicked,
                )
            }
            OverlayMenuMoveButton(
                icon = R.drawable.ds_ic_move,
                contentDescription = stringResource(R.string.content_desc_move_menu),
            )
        }
    }
}


@ComponentPreviews
@Composable
private fun CaptureMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            CaptureMenu(
                isScreenSelection = false,
                isEnabled = true,
                isConfirmEnabled = true,
                isSelectorVisible = true,
                onConfirmClicked = {},
                onCancelClicked = {},
                onToggleSelectorVisibilityClicked = {},
                onHelpClicked = {},
            )
        }
    }
}
