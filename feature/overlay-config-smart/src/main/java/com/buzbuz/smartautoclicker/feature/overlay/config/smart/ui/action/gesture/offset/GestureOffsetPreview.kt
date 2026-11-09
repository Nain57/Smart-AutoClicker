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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.offset


import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * A condition image with the offset applied to its center drawn over it. The user touches or drags on it to pick the
 * offset, in px from the center, within its bounds. It fills the size given by its [modifier], the image is scaled
 * down if it doesn't fit.
 *
 * @param offset the offset to draw, null to draw nothing, when it can't be known before the detection.
 * @param onOffsetChanged called with the offset touched by the user.
 */
@Composable
internal fun GestureOffsetVisualisation(
    offset: IntOffset?,
    onOffsetChanged: (IntOffset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val currentOnOffsetChanged by rememberUpdatedState(onOffsetChanged)

    val primaryColor = KlickrTheme.overlay.viewPrimary
    val backgroundColor = KlickrTheme.overlay.briefBackground
    val selectorStyle = KlickrTheme.overlay.positionSelector

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(Unit) {
                awaitEachGesture {
                    var change = awaitFirstDown()
                    // The text fields don't display the updates of their value while focused
                    focusManager.clearFocus()

                    while (change.pressed) {
                        currentOnOffsetChanged(change.position.toOffsetFromCenter(size))
                        change.consume()
                        change = awaitPointerEvent().changes.firstOrNull { it.id == change.id } ?: break
                    }
                }
            },
    ) {
        Image(
            painter = painterResource(R.drawable.ic_image_condition_big),
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            offset ?: return@Canvas

            val position = center + Offset(offset.x.toFloat(), offset.y.toFloat())
            val radius = selectorStyle.radius.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(backgroundColor, backgroundColor.copy(alpha = 0f)),
                    center = position,
                    radius = radius * 2f,
                ),
                radius = radius * 2f,
                center = position,
            )
            drawCircle(primaryColor, radius, position, style = Stroke(selectorStyle.thickness.toPx()))
            drawCircle(primaryColor, selectorStyle.innerRadius.toPx(), position)
        }
    }
}

/** The pointer keeps being tracked when dragged out of the visualisation, the offset stays on its border. */
private fun Offset.toOffsetFromCenter(size: IntSize): IntOffset =
    IntOffset(
        x = (x.coerceIn(0f, size.width.toFloat()) - size.width / 2f).toInt(),
        y = (y.coerceIn(0f, size.height.toFloat()) - size.height / 2f).toInt(),
    )

private val GestureOffsetPreviewHeight = 400.dp

@ComponentPreviews
@Composable
private fun GestureOffsetVisualisationPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            GestureOffsetVisualisation(
                offset = IntOffset(40, -25),
                onOffsetChanged = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(GestureOffsetPreviewHeight),
            )
        }
    }
}
