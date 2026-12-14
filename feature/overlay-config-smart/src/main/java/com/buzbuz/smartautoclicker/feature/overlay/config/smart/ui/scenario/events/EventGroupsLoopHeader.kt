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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * Header of the event groups list, telling that the groups are executed in a loop, once per screen frame.
 *
 * @param onHelpClicked called when the help button is clicked, to explain the events priority.
 */
@Composable
internal fun EventGroupsLoopHeader(
    onHelpClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onHelpClicked) {
            Icon(
                painter = painterResource(R.drawable.ds_ic_help),
                contentDescription = stringResource(R.string.content_desc_help),
                modifier = Modifier.size(KlickrTheme.dimensions.dialogChoiceIconSize),
            )
        }

        Column {
            Text(
                text = stringResource(R.string.list_header_event_groups_loop).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.list_header_event_groups_loop_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun EventGroupsLoopHeaderPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            EventGroupsLoopHeader(onHelpClicked = {}, modifier = Modifier.padding(KlickrTheme.spacing.l))
        }
    }
}
