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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.event

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/** An action or a trigger condition of an event, displayed as its icon, with a badge if it is not complete. */
@Composable
internal fun EventChildIcon(
    item: EventChildUiItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(onClick = onClick, modifier = modifier.size(EventChildIconSize)) {
        Box(modifier = Modifier.size(EventChildIconSize)) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(KlickrTheme.dimensions.dropdownIconSize),
            )

            if (item.isInError) {
                ErrorBadge(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(KlickrTheme.spacing.s),
                )
            }
        }
    }
}

private val EventChildIconSize = 48.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EventChildIconPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Row(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                EventChildIcon(item = EventChildUiItem(icon = R.drawable.ic_click, isInError = false), onClick = {})
                EventChildIcon(item = EventChildUiItem(icon = R.drawable.ic_wait, isInError = true), onClick = {})
            }
        }
    }
}
