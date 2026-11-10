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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * Displayed instead of the groups or the events lists when they are empty: an icon in a circle, a title and a
 * description, stacked or side by side.
 *
 * @param isWarning true to display it with the warning colors, when the scenario can't be executed as is.
 * @param isHorizontal true to display the icon next to the texts, when there is not enough height to stack them.
 */
@Composable
internal fun EventsEmptyContent(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false,
    isHorizontal: Boolean = false,
) {
    val textAlign = if (isHorizontal) TextAlign.Start else TextAlign.Center
    val texts: @Composable () -> Unit = {
        Text(
            text = title,
            style = KlickrTheme.typography.emptyTitle,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = textAlign,
        )
        Text(
            text = description,
            modifier = Modifier.padding(top = KlickrTheme.spacing.s),
            style = KlickrTheme.typography.emptyDescription,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = textAlign,
        )
    }

    if (isHorizontal) {
        Row(
            modifier = modifier.padding(KlickrTheme.spacing.xl),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmptyIcon(icon, isWarning)
            Column { texts() }
        }
    } else {
        Column(
            modifier = modifier.padding(horizontal = KlickrTheme.spacing.xl, vertical = KlickrTheme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyIcon(icon, isWarning)
            Column(horizontalAlignment = Alignment.CenterHorizontally) { texts() }
        }
    }
}

@Composable
private fun EmptyIcon(@DrawableRes icon: Int, isWarning: Boolean) {
    val containerColor: Color
    val iconColor: Color
    if (isWarning) {
        containerColor = KlickrTheme.colors.warningContainer
        iconColor = KlickrTheme.colors.warning
    } else {
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        iconColor = MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = Modifier
            .size(EmptyIconContainerSize)
            .background(color = containerColor, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(EmptyIconSize),
            tint = iconColor,
        )
    }
}

private val EmptyIconContainerSize = 80.dp
private val EmptyIconSize = 32.dp

@ComponentPreviews
@Composable
private fun EventsEmptyContentPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                EventsEmptyContent(
                    icon = R.drawable.ic_event_group_add,
                    title = "No event groups",
                    description = "Create a group with the + button to start adding events to this scenario.",
                )
                HorizontalDivider()
                EventsEmptyContent(
                    icon = R.drawable.ic_warning,
                    title = "No events in this scenario",
                    description = "A scenario needs at least one event to be executed.",
                    isWarning = true,
                    isHorizontal = true,
                )
            }
        }
    }
}
