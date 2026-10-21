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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.brief

import android.content.res.Configuration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.action.ActionUiItem

@Composable
internal fun SmartActionBriefCard(
    item: ActionUiItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxSize(),
        border = if (item.isInError) BorderStroke(ErrorBorderWidth, MaterialTheme.colorScheme.error) else null,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = KlickrTheme.spacing.l),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
                ) {
                    ActionDetails(item = item, textAlign = TextAlign.Start, modifier = Modifier.weight(1f))
                    ActionIcon(item = item)
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(KlickrTheme.spacing.s),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs, Alignment.CenterVertically),
                ) {
                    ActionIcon(item = item)
                    ActionDetails(item = item, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }

            if (item.isInError) {
                ErrorBadge(modifier = Modifier.align(Alignment.TopEnd).padding(KlickrTheme.spacing.s))
            }
        }
    }
}

@Composable
private fun ActionIcon(item: ActionUiItem) {
    Box(modifier = Modifier.size(ActionIconSize), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(item.icon),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun ActionDetails(item: ActionUiItem, textAlign: TextAlign, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs)) {
        Text(
            text = item.name,
            modifier = Modifier.fillMaxWidth(),
            style = KlickrTheme.typography.cardTitle,
            textAlign = textAlign,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = item.description,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val ErrorBorderWidth = 2.dp
private val ActionIconSize = 40.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SmartActionBriefCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.padding(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            SmartActionBriefCard(
                item = ActionUiItem(
                    id = Identifier(id = 1L),
                    icon = R.drawable.ic_click,
                    name = "Click on reward",
                    description = "Press during 50 ms at a position",
                    isInError = false,
                ),
                onClick = {},
                modifier = Modifier.width(312.dp).height(80.dp),
            )
            SmartActionBriefCard(
                item = ActionUiItem(
                    id = Identifier(id = 2L),
                    icon = R.drawable.ic_wait,
                    name = "Wait",
                    description = "Invalid action",
                    isInError = true,
                ),
                onClick = {},
                modifier = Modifier.size(124.dp),
            )
        }
    }
}
