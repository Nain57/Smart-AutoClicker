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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.brief

import android.content.res.Configuration

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/** The width of a card in a brief panel, depending on the orientation. */
internal val briefCardWidth: Dp
    @Composable
    @ReadOnlyComposable
    get() =
        if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) BriefCardWidthLandscape
        else BriefCardWidthPortrait

/** The width of a card in a brief panel in portrait, as the portraitItemWidth of an ItemBriefScreenOverlay. */
internal val BriefCardWidthPortrait = 300.dp
private val BriefCardWidthLandscape = 225.dp

/** The size of a card in a brief panel in landscape, as the landscapeItemSize of an ItemBriefScreenOverlay. */
internal val BriefCardLandscapeSize = DpSize(BriefCardWidthLandscape, 80.dp)
