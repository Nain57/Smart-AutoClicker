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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.CardStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.NoCardPadding
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.ScreenConditionThumbnail
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem.Valid.Smart.EventItem
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem.Valid.Smart.EventVisualization

import java.util.Locale

/**
 * Card of an event in the details of a smart scenario: the first condition of the event, its name and the number of
 * actions and conditions.
 */
@Composable
internal fun ScenarioEventCard(
    item: EventItem,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    ContentCard(
        modifier = modifier.size(EventCardSize),
        style = CardStyle.Outlined,
        contentPadding = NoCardPadding,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = KlickrTheme.spacing.xxs)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            when (val visualization = item.visualization) {
                null -> Icon(
                    painter = painterResource(R.drawable.ds_ic_cancel),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )

                is EventVisualization.Screen -> ScreenConditionThumbnail(
                    visualization = visualization.condition,
                    bitmapProvider = bitmapProvider,
                    modifier = Modifier.fillMaxWidth(),
                )

                is EventVisualization.Trigger -> Icon(
                    painter = painterResource(visualization.icon),
                    contentDescription = null,
                    modifier = Modifier.size(TriggerIconSize),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        HorizontalDivider()

        Text(
            text = item.eventName,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KlickrTheme.spacing.s, vertical = KlickrTheme.spacing.xxs)
                .basicMarquee(),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = KlickrTheme.spacing.xxs),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            EventCount(count = item.actionsCount, icon = R.drawable.ic_click_small)
            EventCount(count = item.conditionsCount, icon = R.drawable.ic_condition)
        }
    }
}

@Composable
private fun EventCount(count: Int, @DrawableRes icon: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = String.format(Locale.getDefault(), "%d", count),
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(Modifier.width(KlickrTheme.spacing.xxs))
        Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(EventCountIconSize))
    }
}

private val EventCardSize = 100.dp
private val EventCountIconSize = 14.dp
private val TriggerIconSize = 36.dp

@ComponentPreviews
@Composable
private fun ScenarioEventCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Row(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
            ) {
                previewSmartScenarioItem(id = 1, name = "Scenario").eventsItems.forEach { event ->
                    ScenarioEventCard(item = event, bitmapProvider = { null })
                }
            }
        }
    }
}
