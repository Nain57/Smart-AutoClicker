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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.color


import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

import kotlin.math.roundToInt

/**
 * Edits the value of a [channel] of a RGB color, between 0 and 255.
 *
 * The track displays the colors reachable by moving the slider, the other channels being kept, and the thumb the value
 * of the channel alone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ColorChannelSlider(
    channel: ColorChannel,
    red: Int,
    green: Int,
    blue: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val value = when (channel) {
        ColorChannel.RED -> red
        ColorChannel.GREEN -> green
        ColorChannel.BLUE -> blue
    }
    val trackBrush = remember(channel, red, green, blue) {
        Brush.horizontalGradient(
            listOf(
                colorWithChannel(channel, red, green, blue, CHANNEL_MIN),
                colorWithChannel(channel, red, green, blue, CHANNEL_MAX),
            )
        )
    }
    val thumbColor = colorWithChannel(channel, 0, 0, 0, value)

    // Not rememberSliderState: it ignores later value changes, but this slider is controlled by the caller.
    val sliderState = remember { SliderState(value = value.toFloat(), trackRange = CHANNEL_MIN.toFloat()..CHANNEL_MAX.toFloat()) }
    sliderState.value = value.toFloat()

    Slider(
        state = sliderState,
        onValueChange = { onValueChange(it.roundToInt()) },
        modifier = modifier.fillMaxWidth(),
        thumb = {
            Box(
                modifier = Modifier
                    .size(ThumbSize)
                    .border(ThumbBorderWidth, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                    .padding(ThumbBorderWidth)
                    .background(thumbColor, CircleShape),
            )
        },
        track = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TrackHeight)
                    .background(trackBrush, CircleShape),
            )
        },
    )
}

private fun colorWithChannel(channel: ColorChannel, red: Int, green: Int, blue: Int, value: Int): Color =
    when (channel) {
        ColorChannel.RED -> Color(value, green, blue)
        ColorChannel.GREEN -> Color(red, value, blue)
        ColorChannel.BLUE -> Color(red, green, value)
    }

private const val CHANNEL_MIN = 0
private const val CHANNEL_MAX = 255

private val ThumbSize = 20.dp
private val ThumbBorderWidth = 2.dp
private val TrackHeight = 12.dp

@ComponentPreviews
@Composable
private fun ColorChannelSliderPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            var red by remember { mutableIntStateOf(200) }
            var green by remember { mutableIntStateOf(120) }
            var blue by remember { mutableIntStateOf(40) }

            Column(modifier = Modifier.padding(KlickrTheme.spacing.l)) {
                ColorChannelSlider(ColorChannel.RED, red, green, blue, onValueChange = { red = it })
                ColorChannelSlider(ColorChannel.GREEN, red, green, blue, onValueChange = { green = it })
                ColorChannelSlider(ColorChannel.BLUE, red, green, blue, onValueChange = { blue = it })
            }
        }
    }
}
