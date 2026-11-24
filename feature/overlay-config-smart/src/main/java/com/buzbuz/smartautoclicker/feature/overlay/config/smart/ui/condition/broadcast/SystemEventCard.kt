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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toShortActionName

/** @param event the selected event, null if there is none. */
@Composable
internal fun SystemEventCard(
    event: SystemBroadcast?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        if (event == null) {
            SelectorField(
                title = stringResource(R.string.field_system_event_title),
                onClick = onClick,
                description = FieldDescription.Single(stringResource(R.string.field_system_event_desc)),
                isError = true,
            )
        } else {
            SelectorField(
                title = stringResource(event.nameRes),
                onClick = onClick,
                description = FieldDescription.Single(
                    stringResource(
                        R.string.field_system_event_selected_desc,
                        stringResource(event.category.nameRes),
                        event.action.toShortActionName(),
                    )
                ),
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun SystemEventCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            SystemEventCard(
                event = SystemBroadcast.SCREEN_ON,
                onClick = {},
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}
