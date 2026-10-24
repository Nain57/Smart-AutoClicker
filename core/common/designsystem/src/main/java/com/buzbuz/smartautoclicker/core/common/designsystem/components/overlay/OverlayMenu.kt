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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Background of the floating menus drawn over the user's screen.
 * It ignores the light/dark mode and the dynamic colors, as the rest of [KlickrTheme.overlay].
 */
@Composable
fun OverlayMenuSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(KlickrTheme.overlay.menuShape)
            .background(KlickrTheme.overlay.menuBackground),
    ) {
        content()
    }
}

/** Vertical list of [OverlayMenuButton], to be placed in an [OverlayMenuSurface]. */
@Composable
fun OverlayMenuButtonColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.padding(KlickrTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/**
 * Icon button of the floating menus.
 *
 * @param onClick null when the button handles its own pointer input through the [modifier], such as a drag.
 * @param iconPadding space between the icon and the button bounds. The menu icons fill the whole button by default.
 */
@Composable
fun OverlayMenuButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    iconPadding: Dp = 0.dp,
) {
    OverlayMenuButton(painterResource(icon), contentDescription, modifier, onClick, enabled, iconPadding)
}

/** [OverlayMenuButton] displaying a [Painter], such as an animated vector. */
@Composable
fun OverlayMenuButton(
    painter: Painter,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    iconPadding: Dp = 0.dp,
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(KlickrTheme.overlay.menuContent),
        modifier = modifier
            .size(KlickrTheme.dimensions.overlayMenuButtonSize)
            .alpha(if (enabled) ALPHA_ENABLED else ALPHA_DISABLED)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .padding(iconPadding),
    )
}

private const val ALPHA_ENABLED = 1f
private const val ALPHA_DISABLED = 0.4f

@ComponentPreviews
@Composable
private fun OverlayMenuPreview() {
    KlickrTheme(dynamicColor = false) {
        Row(modifier = Modifier.padding(KlickrTheme.spacing.l)) {
            OverlayMenuSurface {
                OverlayMenuButtonColumn {
                    OverlayMenuButton(icon = R.drawable.ds_ic_add, contentDescription = "Add", onClick = {})
                    OverlayMenuButton(
                        icon = R.drawable.ds_ic_add,
                        contentDescription = "Add with padding",
                        onClick = {},
                        iconPadding = KlickrTheme.spacing.m,
                    )
                    OverlayMenuButton(
                        icon = R.drawable.ds_ic_clear,
                        contentDescription = "Disabled",
                        onClick = {},
                        enabled = false,
                    )
                    OverlayMenuButton(icon = R.drawable.ds_ic_finger, contentDescription = "Drag handle")
                }
            }
        }
    }
}
