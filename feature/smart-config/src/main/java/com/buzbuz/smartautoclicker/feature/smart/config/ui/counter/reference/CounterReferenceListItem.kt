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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.counter.reference

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/** A reference of the [CounterReferenceDialog]: the event, the action or condition in it, and its effect. */
@Composable
internal fun CounterReferenceListItem(
    item: CounterReferenceUiItem,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
            IconText(
                icon = item.eventIconRes,
                text = item.eventName,
                style = KlickrTheme.typography.listItemTitle,
            )
            IconText(
                icon = item.elementIconRes,
                text = item.elementName,
                style = KlickrTheme.typography.listItemDescription,
            )
            Text(
                text = item.referenceDesc,
                style = KlickrTheme.typography.listItemDescription,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun IconText(@DrawableRes icon: Int, text: String, style: TextStyle) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(icon), contentDescription = null)
        Text(text = text, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CounterReferenceListItemPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            CounterReferenceListItem(
                item = previewCounterReferenceItem(),
                modifier = Modifier.padding(KlickrTheme.spacing.l),
            )
        }
    }
}

internal fun previewCounterReferenceItem(
    eventName: String = "First step event",
    elementName: String = "Click on item",
): CounterReferenceUiItem =
    CounterReferenceUiItem(
        elementIconRes = R.drawable.ic_click,
        elementName = elementName,
        eventIconRes = R.drawable.ic_screen_event,
        eventName = eventName,
        referenceDesc = "Set to 42",
    )
