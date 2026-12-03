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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.TriggerConditionUiItem

/**
 * A trigger condition laid out like a [ScreenConditionWideCard], with the same height: its type icon in place of the
 * thumbnail, its name and its description.
 *
 * @param trailingContent displayed at the end of the card, after the error badge.
 */
@Composable
internal fun TriggerConditionWideCard(
    item: TriggerConditionUiItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    WideConditionCard(
        onClick = onClick,
        modifier = modifier,
        thumbnail = {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                modifier = Modifier.size(IconSize),
            )
        },
        trailingContent = {
            if (item.isInError) ErrorBadge()
            trailingContent?.invoke()
        },
    ) {
        WideConditionCardTitle(title = item.name)
        WideConditionCardDescription(description = item.description, isInError = item.isInError)
    }
}

private val IconSize = 32.dp

@ComponentPreviews
@Composable
private fun TriggerConditionWideCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.padding(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            TriggerConditionWideCard(
                item = TriggerConditionUiItem(
                    id = Identifier(id = 1L),
                    name = "Every 10 seconds",
                    description = "10 s after event is enabled",
                    icon = R.drawable.ic_condition_timer_reached,
                    isInError = false,
                ),
                onClick = {},
                trailingContent = { Checkbox(checked = true, onCheckedChange = null) },
            )
            TriggerConditionWideCard(
                item = TriggerConditionUiItem(
                    id = Identifier(id = 2L),
                    name = "Broadcast",
                    description = "Broadcast received: ",
                    icon = R.drawable.ic_condition_broadcast_received,
                    isInError = true,
                ),
                onClick = {},
                trailingContent = { Checkbox(checked = false, onCheckedChange = null) },
            )
        }
    }
}
