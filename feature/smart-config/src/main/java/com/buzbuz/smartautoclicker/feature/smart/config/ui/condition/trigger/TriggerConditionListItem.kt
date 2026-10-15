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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.trigger

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ChoiceListItem
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.TriggerConditionUiItem

/** A trigger condition of the [TriggerConditionListDialog]: its name, its description and its type icon. */
@Composable
internal fun TriggerConditionListItem(
    item: TriggerConditionUiItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceListItem(
        title = item.name,
        description = item.description,
        onClick = onClick,
        modifier = modifier,
        icon = {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                tint = if (item.isInError) MaterialTheme.colorScheme.error else LocalContentColor.current,
            )
        },
    )
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TriggerConditionListItemPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                TriggerConditionListItem(
                    item = previewTriggerConditionItem(id = 1, name = "Every 10 seconds", isInError = false),
                    onClick = {},
                )
                HorizontalDivider()
                TriggerConditionListItem(
                    item = previewTriggerConditionItem(id = 2, name = "Broadcast", isInError = true),
                    onClick = {},
                )
            }
        }
    }
}

internal fun previewTriggerConditionItem(id: Long, name: String, isInError: Boolean): TriggerConditionUiItem =
    TriggerConditionUiItem(
        id = Identifier(id = id),
        name = name,
        description = if (isInError) "Broadcast received: " else "10 s after event is enabled",
        icon = if (isInError) R.drawable.ic_broadcast_received else R.drawable.ic_timer_reached,
        isInError = isInError,
    )
