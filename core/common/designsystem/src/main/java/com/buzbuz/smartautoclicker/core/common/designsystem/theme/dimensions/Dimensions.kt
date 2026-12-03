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
package com.buzbuz.smartautoclicker.core.common.designsystem.theme.dimensions

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp


/** Fixed sizes of the app components. */
@Immutable
data class Dimensions(
    val minTouchTarget: Dp = 48.dp,
    val itemHeight: Dp = 48.dp,
    val itemHeightBig: Dp = 62.dp,
    val fieldMinHeight: Dp = 48.dp,
    val errorBadgeSize: Dp = 6.dp,
    val dialogTopBarHeight: Dp = 65.dp,
    val dialogNavigationMinHeight: Dp = 600.dp,
    val dialogSelectionMinHeight: Dp = 400.dp,
    val dialogChoiceIconSize: Dp = 32.dp,
    val dropdownIconSize: Dp = 24.dp,
    val iconButtonIconSize: Dp = 24.dp,
    val titleButtonWidth: Dp = 56.dp,
    val titleButtonIconSize: Dp = 20.dp,
    val overlayMenuButtonSize: Dp = 48.dp,
    val segmentedButtonHeight: Dp = 32.dp,
    val segmentedButtonMinWidth: Dp = 40.dp,
    val elevationLevel2: Dp = 3.dp,
    val elevationLevel3: Dp = 6.dp,
)
