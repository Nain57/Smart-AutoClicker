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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions

import android.graphics.Point

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.DumbActionDetails

/**
 * A dumb action of a list: its type, its name and its details.
 *
 * @param isReorderable true to display the drag and drop icon at the start.
 */
@Composable
internal fun DumbActionListItem(
    details: DumbActionDetails,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isReorderable: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
            .clickable(onClick = onClick)
            .padding(end = KlickrTheme.spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isReorderable) {
            Icon(
                painter = painterResource(R.drawable.ds_ic_drag_handle),
                contentDescription = stringResource(R.string.content_desc_drag_and_drop),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(KlickrTheme.dimensions.minTouchTarget).padding(KlickrTheme.spacing.m),
            )
        } else {
            Spacer(modifier = Modifier.width(KlickrTheme.spacing.l))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = KlickrTheme.spacing.s),
        ) {
            Text(
                text = details.name,
                style = KlickrTheme.typography.listItemTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = details.detailsText,
                style = KlickrTheme.typography.listItemDescription,
                color = if (details.haveError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                fontStyle = FontStyle.Italic,
            )
            details.repeatCountText?.let { repeatCountText ->
                Text(
                    text = repeatCountText,
                    style = KlickrTheme.typography.listItemDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontStyle = FontStyle.Italic,
                )
            }
        }

        Icon(
            painter = painterResource(details.icon),
            contentDescription = stringResource(R.string.content_desc_action_icon),
            modifier = Modifier
                .padding(start = KlickrTheme.spacing.s)
                .size(KlickrTheme.dimensions.dialogChoiceIconSize),
        )
    }
}

/** The key of an action in a lazy layout: the keys must be saveable in a Bundle. */
internal val Identifier.listKey: String
    get() = "$databaseId/$tempId"

@ComponentPreviews
@Composable
private fun DumbActionListItemPreview() {
    val click = DumbAction.DumbClick(
        id = Identifier(id = 1L),
        scenarioId = Identifier(id = 1L),
        name = "Click on the button",
        priority = 0,
        position = Point(120, 450),
        pressDurationMs = 50,
        repeatCount = 10,
        isRepeatInfinite = false,
        repeatDelayMs = 0,
    )

    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                DumbActionListItem(
                    details = DumbActionDetails(
                        icon = R.drawable.ic_action_click,
                        name = click.name,
                        detailsText = "During 50 ms at [120, 450]",
                        repeatCountText = "Repeat 10 times",
                        haveError = false,
                        action = click,
                    ),
                    onClick = {},
                    isReorderable = true,
                )

                HorizontalDivider()

                DumbActionListItem(
                    details = DumbActionDetails(
                        icon = R.drawable.ic_action_pause,
                        name = "",
                        detailsText = "Invalid action",
                        repeatCountText = null,
                        haveError = true,
                        action = DumbAction.DumbPause(
                            id = Identifier(id = 2L),
                            scenarioId = Identifier(id = 1L),
                            name = "",
                            pauseDurationMs = 1000,
                        ),
                    ),
                    onClick = {},
                )
            }
        }
    }
}
