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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.prototype

import android.view.MotionEvent

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

import com.buzbuz.smartautoclicker.core.common.overlays.compose.R
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.menu.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.menu.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.ui.R as UiR

/** Prototype of the smart scenario main menu, to evaluate the Compose overlays. */
data object SmartMainMenuDestination : MenuDestination

@Composable
fun SmartMainMenu(
    modifier: Modifier = Modifier,
    onStopClicked: () -> Unit = {},
    onConfigClicked: () -> Unit = {},
    onBriefClicked: () -> Unit = {},
    onTutorialClicked: () -> Unit = {},
    onBriefButtonPositioned: (screenBounds: Rect) -> Unit = {},
) {
    var isPlaying by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = modifier
            .clip(MENU_SHAPE)
            .background(colorResource(UiR.color.overlayMenuBackground)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MenuButtons(
            isPlaying = isPlaying,
            onPlayPauseClicked = { isPlaying = !isPlaying },
            onStopClicked = onStopClicked,
            onConfigClicked = onConfigClicked,
            onBriefClicked = onBriefClicked,
            onTutorialClicked = onTutorialClicked,
            onBriefButtonPositioned = onBriefButtonPositioned,
        )

        // Changed in the same transition than the buttons: the window is resized only once for both
        AnimatedVisibility(
            visible = isPlaying,
            enter = expandHorizontally(tween(RESIZE_DURATION_MS)) + fadeIn(tween(RESIZE_DURATION_MS)),
            exit = shrinkHorizontally(tween(RESIZE_DURATION_MS)) + fadeOut(tween(RESIZE_DURATION_MS)),
        ) {
            LiveDebugPanel(info = rememberDummyLiveDebugInfo())
        }
    }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
private fun MenuButtons(
    isPlaying: Boolean,
    onPlayPauseClicked: () -> Unit,
    onStopClicked: () -> Unit,
    onConfigClicked: () -> Unit,
    onBriefClicked: () -> Unit,
    onTutorialClicked: () -> Unit,
    onBriefButtonPositioned: (screenBounds: Rect) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MenuButton(
            painter = rememberAnimatedVectorPainter(
                animatedImageVector = AnimatedImageVector.animatedVectorResource(UiR.drawable.anim_play_pause),
                atEnd = isPlaying,
            ),
            contentDescription = stringResource(UiR.string.content_desc_play_pause_scenario),
            modifier = Modifier.clickable(onClick = onPlayPauseClicked),
        )
        // Lookahead aware: the menu window is resized once, to the biggest size, instead of on each frame
        AnimatedVisibility(
            visible = !isPlaying,
            enter = expandVertically(tween(RESIZE_DURATION_MS)) + fadeIn(tween(RESIZE_DURATION_MS)),
            exit = shrinkVertically(tween(RESIZE_DURATION_MS)) + fadeOut(tween(RESIZE_DURATION_MS)),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MenuButton(
                    iconRes = UiR.drawable.ic_stop,
                    contentDescription = stringResource(UiR.string.content_desc_stop_clicker),
                    modifier = Modifier.clickable(onClick = onStopClicked),
                )
                MenuButton(
                    iconRes = UiR.drawable.ic_settings_filled,
                    contentDescription = stringResource(R.string.content_desc_open_event_list),
                    modifier = Modifier.clickable(onClick = onConfigClicked),
                )
                MenuButton(
                    iconRes = UiR.drawable.ic_screen_event,
                    contentDescription = stringResource(R.string.content_desc_open_brief),
                    modifier = Modifier
                        .clickable(onClick = onBriefClicked)
                        .onGloballyPositioned { onBriefButtonPositioned(it.screenBounds()) },
                )
                MenuButton(
                    iconRes = UiR.drawable.ic_tutorials,
                    contentDescription = stringResource(R.string.content_desc_open_tutorial),
                    modifier = Modifier.clickable(onClick = onTutorialClicked),
                )
            }
        }
        MenuButton(
            iconRes = UiR.drawable.ic_move,
            contentDescription = stringResource(UiR.string.content_desc_move_menu),
            modifier = Modifier.moveMenuWindowOnDrag(LocalOverlayMenuWindow.current),
        )
    }
}

@Composable
internal fun MenuButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    MenuButton(painterResource(iconRes), contentDescription, modifier)
}

@Composable
internal fun MenuButton(
    painter: Painter,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(colorResource(UiR.color.overlayMenuButtons)),
        modifier = modifier.size(MENU_BUTTON_SIZE),
    )
}

/**
 * The pointer positions given by Compose are local to the window, and the window moves under the finger: use the raw
 * screen positions of the MotionEvents to compute the deltas instead.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun Modifier.moveMenuWindowOnDrag(window: OverlayMenuWindow): Modifier {
    val lastRawPosition = remember { FloatArray(2) }

    return pointerInteropFilter { event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastRawPosition[0] = event.rawX
                lastRawPosition[1] = event.rawY
                true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - lastRawPosition[0]).toInt()
                val dy = (event.rawY - lastRawPosition[1]).toInt()
                if (dx != 0 || dy != 0) {
                    // Only consume the integer part, or slow drags would never move the window
                    lastRawPosition[0] += dx
                    lastRawPosition[1] += dy
                    window.moveBy(dx, dy)
                }
                true
            }

            else -> false
        }
    }
}

/** Same values as AppTheme.Overlay.FloatingMenu styles of core:common:ui. */
internal val MENU_SHAPE = RoundedCornerShape(10.dp)
internal val MENU_BUTTON_SIZE = 48.dp

/** Same as the default LayoutTransition duration, used by the View based menus. */
private const val RESIZE_DURATION_MS = 300

private fun LayoutCoordinates.screenBounds(): Rect =
    Rect(positionOnScreen(), size.toSize())
