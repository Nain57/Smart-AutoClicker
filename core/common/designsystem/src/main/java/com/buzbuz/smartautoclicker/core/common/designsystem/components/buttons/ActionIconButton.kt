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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/** Emphasis of an icon button, from the lowest ([Standard]) to the highest ([Filled]). */
enum class IconButtonStyle { Standard, Outlined, FilledTonal, Filled }

/**
 * Button displaying a single icon.
 *
 * @param contentDescription read by accessibility services. Null only if the button is described by a nearby text.
 */
@Composable
fun ActionIconButton(
    @DrawableRes icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IconButtonStyle = IconButtonStyle.Standard,
    enabled: Boolean = true,
) {
    val content: @Composable () -> Unit = {
        // Icon uses the drawable intrinsic size, some icons are not declared with the standard size.
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            modifier = Modifier.size(KlickrTheme.dimensions.iconButtonIconSize),
        )
    }

    when (style) {
        IconButtonStyle.Standard ->
            IconButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
        IconButtonStyle.Outlined ->
            OutlinedIconButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
        IconButtonStyle.FilledTonal ->
            FilledTonalIconButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
        IconButtonStyle.Filled ->
            FilledIconButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    }
}

@ComponentPreviews
@Composable
private fun ActionIconButtonPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                listOf(true, false).forEach { enabled ->
                    Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
                        IconButtonStyle.entries.forEach { style ->
                            ActionIconButton(
                                icon = R.drawable.ds_ic_add,
                                contentDescription = null,
                                onClick = {},
                                style = style,
                                enabled = enabled,
                            )
                        }
                    }
                }
            }
        }
    }
}
