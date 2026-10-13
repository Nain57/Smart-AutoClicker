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
package com.buzbuz.smartautoclicker.core.common.designsystem.theme.styles

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Style of the overlays drawn directly over the user's screen (floating menu, selectors, debug info...).
 * They must remain readable over any app content, so they ignore the light/dark mode and dynamic colors.
 */
@Immutable
data class OverlayStyle(
    val menuBackground: Color = Color(0x77000000),
    val menuContent: Color = Color(0xFFFFFFFF),
    val viewPrimary: Color = Color(0xFFFFFFFF),
    val viewAccentPrimary: Color = Color(0xFF4CAF50),
    val viewAccentSecondary: Color = Color(0xFF448AFF),
    val selectorBackground: Color = Color(0x77000000),
    val briefBackground: Color = Color(0x99000000),
    val gestureRecorder: Color = Color(0xFFF00006),
    val scrim: Color = Color(0xBB000000),
    val menuShape: Shape = RoundedCornerShape(10.dp),
    val text: TextStyle = OverlayTextStyle.copy(fontSize = 16.sp),
    val textBig: TextStyle = OverlayTextStyle.copy(fontSize = 26.sp),
    val debugText: TextStyle = OverlayTextStyle.copy(fontSize = 14.sp),
    val debugTextSmall: TextStyle = OverlayTextStyle.copy(fontSize = 13.sp),
    val positionSelector: PositionSelectorStyle = PositionSelectorStyle(),
    val gestureRecorderStroke: GestureRecorderStyle = GestureRecorderStyle(),
    val pixelSelector: PixelSelectorStyle = PixelSelectorStyle(),
    val areaSelector: AreaSelectorStyle = AreaSelectorStyle(),
    val imageSelector: ImageSelectorStyle = ImageSelectorStyle(),
)

private val OverlayTextStyle = TextStyle(
    color = Color(0xFFFFFFFF),
    fontWeight = FontWeight.Medium,
)
