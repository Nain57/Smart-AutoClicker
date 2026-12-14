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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.color.capture

import android.graphics.Point
import android.widget.Toast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButtonColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuSurface
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.ui.composable.selector.PixelSelectorScreenOverlay
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * Captures the screen, and lets the user select a pixel of the capture to pick its color.
 *
 * The overlay windows are not restored after a process death, holding [onColorSelected] in the destination is safe.
 *
 * @param onColorSelected called with the selected pixel, in screen pixels, and its color, once the menu is closed.
 */
internal class ColorCaptureDestination(
    val onColorSelected: (position: Point, color: Int) -> Unit,
) : MenuDestination, TutorialMonitoredDestination {
    override val menuPositionKey: String = "SmartColorCapture"
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.COLOR_CAPTURE_MENU
}

@Composable
internal fun ColorCaptureScreen(
    backStack: OverlayBackStack,
    destination: ColorCaptureDestination,
    viewModel: ColorCaptureViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    when (val state = uiState) {
        is ColorCaptureUiState.ScreenSelection -> {
            if (state.isCaptureFailed) LaunchedEffect(state) {
                Toast.makeText(context, R.string.toast_capture_failed, Toast.LENGTH_LONG).show()
                viewModel.onCaptureFailureShown()
            }

            ColorCaptureMenu(
                isScreenSelection = true,
                isSelectorVisible = false,
                onConfirmClicked = dropUnlessResumed(block = viewModel::captureScreen),
                onCancelClicked = dropUnlessResumed(block = close),
                onToggleSelectorVisibilityClicked = {},
            )
        }

        // The menu is not displayed, to be absent from the capture
        ColorCaptureUiState.Capturing -> Unit

        is ColorCaptureUiState.PixelSelection -> ColorCapturePixelSelection(
            state = state,
            onPixelSelected = viewModel::selectPixel,
            onConfirmClicked = {
                close()
                destination.onColorSelected(Point(state.selectedPixel), state.selectedColor)
            },
            onCancelClicked = viewModel::cancelPixelSelection,
        )
    }
}

@Composable
private fun ColorCapturePixelSelection(
    state: ColorCaptureUiState.PixelSelection,
    onPixelSelected: (x: Int, y: Int) -> Unit,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
) {
    val capture = remember(state.screenshot) { state.screenshot.asImageBitmap() }
    var isSelectorVisible by remember(state.screenshot) { mutableStateOf(true) }

    ColorCaptureMenu(
        isScreenSelection = false,
        isSelectorVisible = isSelectorVisible,
        onConfirmClicked = dropUnlessResumed(block = onConfirmClicked),
        onCancelClicked = dropUnlessResumed(block = onCancelClicked),
        onToggleSelectorVisibilityClicked = { isSelectorVisible = !isSelectorVisible },
    )

    PixelSelectorScreenOverlay(
        capture = capture,
        selectedPixel = IntOffset(state.selectedPixel.x, state.selectedPixel.y),
        selectedColor = Color(state.selectedColor),
        selectedColorText = state.selectedColorText,
        onPixelSelected = { pixel -> onPixelSelected(pixel.x, pixel.y) },
        visible = isSelectorVisible,
    )
}

/** @param isScreenSelection true while the user is selecting the screen to capture, false once it is captured. */
@Composable
internal fun ColorCaptureMenu(
    isScreenSelection: Boolean,
    isSelectorVisible: Boolean,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    onToggleSelectorVisibilityClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayMenuSurface(modifier = modifier) {
        OverlayMenuButtonColumn {
            OverlayMenuButton(
                icon = if (isScreenSelection) R.drawable.ic_capture else R.drawable.ic_color_validate,
                contentDescription =
                    if (isScreenSelection) stringResource(R.string.item_header_button_capture)
                    else stringResource(R.string.content_desc_confirm),
                onClick = onConfirmClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ds_ic_cancel,
                contentDescription = stringResource(R.string.content_desc_go_back),
                onClick = onCancelClicked,
            )
            if (!isScreenSelection) {
                OverlayMenuButton(
                    icon = if (isSelectorVisible) R.drawable.ds_ic_visible_on else R.drawable.ds_ic_visible_off,
                    contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                    onClick = onToggleSelectorVisibilityClicked,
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
private fun ColorCaptureMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            ColorCaptureMenu(
                isScreenSelection = false,
                isSelectorVisible = true,
                onConfirmClicked = {},
                onCancelClicked = {},
                onToggleSelectorVisibilityClicked = {},
            )
        }
    }
}
