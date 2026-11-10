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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * Bar below the events of a group, with the group name and summary, and a button opening the group configuration.
 *
 * @param onBackClick called when the back button is clicked. Null to hide it, when the groups list is still visible.
 */
@Composable
internal fun EventGroupFooter(
    name: String,
    description: String,
    onConfigClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
                .padding(vertical = KlickrTheme.spacing.s, horizontal = KlickrTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBackClick != null) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        painter = painterResource(R.drawable.ds_ic_chevron_left),
                        contentDescription = stringResource(R.string.content_desc_back_to_event_groups),
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(KlickrTheme.spacing.m))
            }

            Column(modifier = Modifier.weight(1f).padding(horizontal = KlickrTheme.spacing.xs)) {
                Text(
                    text = name,
                    style = KlickrTheme.typography.listItemTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = KlickrTheme.typography.listItemDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onConfigClick) {
                Icon(
                    painter = painterResource(R.drawable.ds_ic_settings),
                    contentDescription = stringResource(R.string.content_desc_event_group_config),
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun EventGroupFooterPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                EventGroupFooter(
                    name = "Battle loop",
                    description = eventGroupDescription(eventsCount = 6, disabledEventsCount = 1),
                    onConfigClick = {},
                    onBackClick = {},
                )
                EventGroupFooter(
                    name = "Default group",
                    description = eventGroupDescription(eventsCount = 0, disabledEventsCount = 0),
                    onConfigClick = {},
                )
            }
        }
    }
}
