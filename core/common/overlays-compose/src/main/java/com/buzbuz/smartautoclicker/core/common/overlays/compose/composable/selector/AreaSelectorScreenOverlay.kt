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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.selector

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.toSize

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.ScreenOverlay
import com.buzbuz.smartautoclicker.core.ui.R

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * A resizable rectangle over the screen, below the menu, allowing the user to select an area of the screen. Hints
 * show how to move and resize it when it is displayed, and during the gestures.
 *
 * Only usable in the content of a MenuDestination, as [ScreenOverlay]. The positions of the [state] are screen
 * positions.
 *
 * @param visible false to hide the selector, letting the touches reach the application below.
 */
@Composable
fun AreaSelectorScreenOverlay(
    state: AreaSelectorState,
    visible: Boolean = true,
) {
    val style = KlickrTheme.overlay
    val areaStyle = style.areaSelector

    // The content of the ScreenOverlay is lost when the menu is hidden: the states are hoisted here
    val selectorAlpha = remember(state) { Animatable(0f) }
    val hintsAlpha = remember(state) { Animatable(0f) }
    var shownHints by remember(state) { mutableStateOf(AreaSelectorGesture.entries.toSet()) }

    LaunchedEffect(state) {
        val showSpec = tween<Float>(areaStyle.showAnimationDurationMs, easing = LinearEasing)
        launch { hintsAlpha.animateTo(1f, showSpec) }
        selectorAlpha.animateTo(1f, showSpec)

        snapshotFlow { state.currentGesture }.collectLatest { gesture ->
            if (gesture != null) {
                shownHints = setOf(gesture)
                hintsAlpha.snapTo(1f)
            } else {
                delay(areaStyle.hintsAllFadeDelayMs.toLong())
                hintsAlpha.animateTo(0f, tween(areaStyle.hintFadeDurationMs, easing = FastOutSlowInEasing))
            }
        }
    }

    val hintPainters = AreaSelectorHintIcon.entries.associateWith { icon -> painterResource(icon.drawableRes) }
    val hintsColorFilter = ColorFilter.tint(style.viewPrimary)
    val density = LocalDensity.current
    val handleSizePx = with(density) { areaStyle.resizeHandleSize.toPx() }

    ScreenOverlay(visible = visible) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size -> state.setBounds(Rect(Offset.Zero, size.toSize())) }
                .pointerInput(state, handleSizePx) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        if (!state.startGesture(down.position, handleSizePx)) return@awaitEachGesture

                        down.consume()
                        try {
                            drag(down.id) { change ->
                                state.onGestureMoved(change.positionChange())
                                change.consume()
                            }
                        } finally {
                            state.endGesture()
                        }
                    }
                },
        ) {
            val selection = state.selectedArea
            drawSelectorBackground(selection, style.selectorBackground, selectorAlpha.value)
            drawSelectorBorder(
                selection = selection,
                thickness = areaStyle.thickness.toPx(),
                cornerRadius = areaStyle.cornerRadius.toPx(),
                color = style.viewPrimary,
                alpha = selectorAlpha.value,
            )

            getAreaSelectorHints(
                selection = selection,
                bounds = Rect(Offset.Zero, size),
                shownGestures = shownHints,
                iconSize = areaStyle.hintIconSize.toPx(),
                iconMargin = areaStyle.hintIconMargin.toPx(),
            ).forEach { hint ->
                drawHint(hint, hintPainters.getValue(hint.icon), hintsColorFilter, hintsAlpha.value)
            }
        }
    }
}

/** Darkens the screen around the [selection]. */
private fun DrawScope.drawSelectorBackground(selection: Rect, color: Color, alpha: Float) {
    val path = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(Offset.Zero, size))
        addRect(selection)
    }
    drawPath(path, color, alpha = alpha)
}

/** Draws the border around the [selection], without covering it. */
private fun DrawScope.drawSelectorBorder(
    selection: Rect,
    thickness: Float,
    cornerRadius: Float,
    color: Color,
    alpha: Float,
) {
    val halfThickness = thickness / 2
    drawRoundRect(
        color = color,
        topLeft = Offset(selection.left - halfThickness, selection.top - halfThickness),
        size = Size(selection.width + thickness, selection.height + thickness),
        cornerRadius = CornerRadius(cornerRadius),
        style = Stroke(width = thickness),
        alpha = alpha,
    )
}

private fun DrawScope.drawHint(hint: AreaSelectorHint, painter: Painter, colorFilter: ColorFilter, alpha: Float) {
    translate(left = hint.bounds.left, top = hint.bounds.top) {
        with(painter) { draw(size = hint.bounds.size, alpha = alpha, colorFilter = colorFilter) }
    }
}

private val AreaSelectorHintIcon.drawableRes: Int
    get() = when (this) {
        AreaSelectorHintIcon.MOVE -> R.drawable.ic_hint_move
        AreaSelectorHintIcon.UP -> R.drawable.ic_hint_resize_up
        AreaSelectorHintIcon.DOWN -> R.drawable.ic_hint_resize_down
        AreaSelectorHintIcon.LEFT -> R.drawable.ic_hint_resize_left
        AreaSelectorHintIcon.RIGHT -> R.drawable.ic_hint_resize_right
    }
