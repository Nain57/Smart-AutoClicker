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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.brief

import android.content.res.Configuration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.brief.briefCardWidth

/**
 * An action in the brief panel, [briefCardWidth] wide and filling the height given to it, centered in its space. Its
 * details are on the side of its icon.
 */
@Composable
internal fun SmartActionBriefCard(
    item: ActionUiItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val titleMaxLines = if (isLandscape) 2 else 1

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(onClick = onClick, modifier = modifier.width(briefCardWidth).fillMaxHeight()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = KlickrTheme.spacing.l),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(item.icon),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = KlickrTheme.spacing.m)
                            .size(KlickrTheme.dimensions.dialogChoiceIconSize),
                    )
                    Column(
                        modifier = Modifier.weight(1f).padding(start = KlickrTheme.spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
                    ) {
                        ActionName(name = item.name, maxLines = titleMaxLines)
                        ActionDescription(description = item.description, maxLines = 2)
                    }
                }

                if (item.isInError) {
                    ErrorBadge(modifier = Modifier.align(Alignment.TopEnd).padding(KlickrTheme.spacing.s))
                }
            }
        }
    }
}

@Composable
private fun ActionName(name: String, maxLines: Int) {
    Text(
        text = name,
        modifier = Modifier.fillMaxWidth(),
        style = KlickrTheme.typography.cardTitle,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ActionDescription(description: String, maxLines: Int) {
    Text(
        text = description,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        fontStyle = FontStyle.Italic,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@ComponentPreviews
@Composable
private fun SmartActionBriefCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.width(400.dp).padding(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            PreviewSlot { SmartActionBriefCard(
                item = ActionUiItem(
                    id = Identifier(id = 1L),
                    icon = R.drawable.ic_action_click,
                    name = "Click on reward",
                    description = "Press during 50 ms at a position",
                    isInError = false,
                ),
                onClick = {},
            ) }
            PreviewSlot { SmartActionBriefCard(
                item = ActionUiItem(
                    id = Identifier(id = 2L),
                    icon = R.drawable.ic_action_pause,
                    name = "Wait",
                    description = "Invalid action",
                    isInError = true,
                ),
                onClick = {},
            ) }
        }
    }
}

@Composable
private fun PreviewSlot(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(80.dp)) { content() }
}
