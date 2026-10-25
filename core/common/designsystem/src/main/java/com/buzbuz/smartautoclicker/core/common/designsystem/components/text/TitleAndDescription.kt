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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.text

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


@Composable
fun TitleAndDescription(
    title: String,
    modifier: Modifier = Modifier,
    description: FieldDescription? = null,
    isError: Boolean = false,
    titleIcon: Painter? = null,
) {
    val titleStyle = KlickrTheme.typography.fieldTitle

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.padding(vertical = KlickrTheme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isError) {
                ErrorBadge()
                Spacer(Modifier.width(KlickrTheme.spacing.s))
            }

            // Sized on the title line height, as a compound drawable would be.
            if (titleIcon != null) {
                Icon(
                    painter = titleIcon,
                    contentDescription = null,
                    modifier = Modifier.size(with(LocalDensity.current) { titleStyle.lineHeight.toDp() }),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.width(KlickrTheme.spacing.s))
            }

            Text(
                text = title,
                style = titleStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (description != null) {
            Description(
                description = description,
                modifier = Modifier.padding(vertical = KlickrTheme.spacing.xxs),
                style = KlickrTheme.typography.fieldDescription,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Description(description: FieldDescription, modifier: Modifier, style: TextStyle, color: Color) {
    when (description) {
        is FieldDescription.Single ->
            Text(text = description.text, modifier = modifier, style = style, color = color)

        // All descriptions are laid out on top of each other so the Box takes the height of the tallest one.
        is FieldDescription.Stable -> Box(modifier = modifier) {
            description.texts.forEachIndexed { index, text ->
                Text(
                    text = text,
                    modifier =
                        if (index == description.selectedIndex) Modifier.fillMaxWidth()
                        else Modifier.fillMaxWidth().alpha(0f).clearAndSetSemantics {},
                    style = style,
                    color = color,
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun TitleAndDescriptionPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                TitleAndDescription(title = "Title only")

                TitleAndDescription(
                    title = "Title and description",
                    description = FieldDescription.Single("Simple description"),
                )

                TitleAndDescription(
                    title = "Stable description",
                    description = FieldDescription.Stable(
                        texts = listOf(
                            "Short description",
                            "A much longer description, wrapping on several lines and reserving the height.",
                        ),
                        selectedIndex = 0,
                    ),
                )

                TitleAndDescription(
                    title = "Title icon",
                    description = FieldDescription.Single("Simple description"),
                    titleIcon = painterResource(R.drawable.ds_ic_chevron_right),
                )

                TitleAndDescription(
                    title = "In error",
                    description = FieldDescription.Single("Error description"),
                    isError = true,
                )
            }
        }
    }
}
