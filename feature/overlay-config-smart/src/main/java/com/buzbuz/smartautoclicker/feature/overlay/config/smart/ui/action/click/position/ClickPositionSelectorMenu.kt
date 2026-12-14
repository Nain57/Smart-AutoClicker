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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click.position

import android.graphics.Point
import android.graphics.PointF

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButtonColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuSurface
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.composable.ScreenOverlay
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionBriefVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.brief.SmartActionBriefCanvas

import kotlinx.coroutines.delay

import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/**
 * Selects the position of a click by touching the screen.
 *
 * The overlay windows are not restored after a process death, holding [onPositionSelected] in the destination is safe.
 *
 * @param initialPosition the current position of the click, in screen positions. Null if it has none yet.
 * @param pressDurationMs the press duration of the click, to animate it.
 * @param onPositionSelected called with the selected position, in screen positions, before closing the menu.
 */
internal class ClickPositionSelectorDestination(
    val initialPosition: Point?,
    val pressDurationMs: Long,
    val onPositionSelected: (Point) -> Unit,
) : MenuDestination, TutorialMonitoredDestination {
    override val menuPositionKey: String = "SmartClickPositionSelector"
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.CLICK_POSITION
}

@Composable
internal fun ClickPositionSelectorScreen(
    backStack: OverlayBackStack,
    destination: ClickPositionSelectorDestination,
) {
    // The content of the ScreenOverlay is lost when the menu is hidden: the states are hoisted here
    var selectedPosition by remember { mutableStateOf(destination.initialPosition) }
    var isSelectorVisible by rememberSaveable { mutableStateOf(true) }
    var instructionsShowRequests by remember { mutableIntStateOf(0) }

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    ClickPositionSelectorMenu(
        isConfirmEnabled = selectedPosition != null,
        isSelectorVisible = isSelectorVisible,
        onConfirmClicked = dropUnlessResumed {
            selectedPosition?.let(destination.onPositionSelected)
            close()
        },
        onCancelClicked = dropUnlessResumed(block = close),
        onToggleSelectorVisibilityClicked = {
            isSelectorVisible = !isSelectorVisible
            if (isSelectorVisible) instructionsShowRequests++
        },
    )

    ClickPositionSelectorScreenOverlay(
        position = selectedPosition,
        pressDurationMs = destination.pressDurationMs,
        instructionsShowRequests = instructionsShowRequests,
        onPositionSelected = { selectedPosition = it },
        visible = isSelectorVisible,
    )
}

@Composable
internal fun ClickPositionSelectorMenu(
    isConfirmEnabled: Boolean,
    isSelectorVisible: Boolean,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
    onToggleSelectorVisibilityClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayMenuSurface(modifier = modifier) {
        OverlayMenuButtonColumn {
            OverlayMenuButton(
                icon = R.drawable.ds_ic_confirm,
                contentDescription = stringResource(R.string.content_desc_confirm),
                enabled = isConfirmEnabled,
                onClick = onConfirmClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ds_ic_cancel,
                contentDescription = stringResource(R.string.content_desc_go_back),
                onClick = onCancelClicked,
            )
            OverlayMenuButton(
                icon = if (isSelectorVisible) R.drawable.ds_ic_visible_on else R.drawable.ds_ic_visible_off,
                contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                onClick = onToggleSelectorVisibilityClicked,
            )
            OverlayMenuMoveButton(
                icon = R.drawable.ds_ic_move,
                contentDescription = stringResource(R.string.content_desc_move_menu),
            )
        }
    }
}

/**
 * Displays the click at [position], moved to the touches on the screen. The instructions are displayed for a few
 * seconds, and again each time [instructionsShowRequests] changes.
 */
@Composable
private fun ClickPositionSelectorScreenOverlay(
    position: Point?,
    pressDurationMs: Long,
    instructionsShowRequests: Int,
    onPositionSelected: (Point) -> Unit,
    visible: Boolean,
) {
    val currentOnPositionSelected by rememberUpdatedState(onPositionSelected)
    var areInstructionsVisible by remember { mutableStateOf(true) }

    LaunchedEffect(instructionsShowRequests) {
        areInstructionsVisible = true
        delay(INSTRUCTIONS_AUTO_HIDE_DELAY)
        areInstructionsVisible = false
    }

    ScreenOverlay(visible = visible) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        currentOnPositionSelected(down.position.toPoint())

                        drag(down.id) { change ->
                            change.consume()
                            currentOnPositionSelected(change.position.toPoint())
                        }
                    }
                },
        ) {
            SmartActionBriefCanvas(
                visualization = ActionBriefVisualization.Click(
                    position = position?.let { PointF(it.x.toFloat(), it.y.toFloat()) },
                    pressDurationMs = pressDurationMs,
                ),
                animate = true,
                bitmapProvider = { null },
            )

            AnimatedVisibility(
                visible = areInstructionsVisible,
                modifier = Modifier.align(Alignment.TopCenter),
                enter = slideInVertically { height -> -height },
                exit = slideOutVertically { height -> -height },
            ) {
                Text(
                    text = stringResource(R.string.toast_configure_single_click),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(0f to Color.Black, 0.7f to FadeColor, 1f to Color.Transparent))
                        .padding(
                            start = KlickrTheme.spacing.xl,
                            end = KlickrTheme.spacing.xl,
                            top = KlickrTheme.spacing.xxl,
                            bottom = KlickrTheme.spacing.xxl * 2,
                        ),
                    style = KlickrTheme.overlay.text,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun Offset.toPoint(): Point = Point(x.roundToInt(), y.roundToInt())

private val FadeColor = Color(0x88000000)
private val INSTRUCTIONS_AUTO_HIDE_DELAY = 3.seconds

@ComponentPreviews
@Composable
private fun ClickPositionSelectorMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            ClickPositionSelectorMenu(
                isConfirmEnabled = true,
                isSelectorVisible = true,
                onConfirmClicked = {},
                onCancelClicked = {},
                onToggleSelectorVisibilityClicked = {},
            )
        }
    }
}
