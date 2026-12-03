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

import android.graphics.Bitmap
import android.graphics.Color
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

/**
 * A screen condition filling the width given to it, laid out like a brief card: the preview of what is detected on the
 * side of its name and detection values.
 *
 * @param bitmapProvider loads the bitmap of an image condition, null if it can't be loaded.
 * @param trailingContent displayed at the end of the card, after the error badge.
 */
@Composable
internal fun ScreenConditionWideCard(
    item: ScreenConditionUiItem,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    WideConditionCard(
        onClick = onClick,
        modifier = modifier,
        thumbnail = {
            ScreenConditionThumbnail(
                visualization = item.visualization,
                bitmapProvider = bitmapProvider,
                modifier = Modifier.fillMaxSize(),
            )
        },
        trailingContent = {
            if (item.isInError) ErrorBadge()
            trailingContent?.invoke()
        },
    ) {
        WideConditionCardTitle(title = item.name)
        ScreenConditionWideValues(item = item)
    }
}

/**
 * The layout of the wide condition cards: a square [thumbnail] at the start, the [content] next to it, and the
 * [trailingContent] at the end. All wide cards have the same height, whatever their content, to align them in grids.
 */
@Composable
internal fun WideConditionCard(
    onClick: () -> Unit,
    thumbnail: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(WideConditionThumbnailSize + KlickrTheme.spacing.m * 2),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(KlickrTheme.spacing.m),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(WideConditionThumbnailSize)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
                content = thumbnail,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
            ) {
                content()
            }

            trailingContent()
        }
    }
}

@Composable
internal fun WideConditionCardTitle(title: String, maxLines: Int = 1) {
    Text(
        text = title,
        modifier = Modifier.fillMaxWidth(),
        style = KlickrTheme.typography.cardTitle,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun WideConditionCardDescription(
    description: String,
    isInError: Boolean = false,
    maxLines: Int = 1,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    Text(
        text = description,
        modifier = Modifier.fillMaxWidth(),
        style = style,
        fontStyle = FontStyle.Italic,
        color = if (isInError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ScreenConditionWideValues(item: ScreenConditionUiItem) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
    ) {
        ValueIcon(icon = item.shouldBeDetectedIcon)
        item.detectionTypeIcon?.let { ValueIcon(icon = it) }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xxs),
        ) {
            ValueIcon(icon = R.drawable.ic_threshold)
            Text(
                text = item.thresholdText,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ValueIcon(@DrawableRes icon: Int) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(ValueIconSize),
    )
}

private val WideConditionThumbnailSize = 64.dp
private val ValueIconSize = 18.dp

@ComponentPreviews
@Composable
private fun ScreenConditionWideCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.padding(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            ScreenConditionWideCard(
                item = previewScreenConditionItem(
                    name = "Reward button",
                    visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                    detectionTypeIcon = R.drawable.ic_detect_exact,
                    isInError = false,
                ),
                bitmapProvider = { null },
                onClick = {},
                trailingContent = { Checkbox(checked = true, onCheckedChange = null) },
            )
            ScreenConditionWideCard(
                item = previewScreenConditionItem(
                    name = "Red pixel",
                    visualization = ScreenConditionVisualization.Color(Color.RED),
                    isInError = false,
                ),
                bitmapProvider = { null },
                onClick = {},
            )
            ScreenConditionWideCard(
                item = previewScreenConditionItem(
                    name = "Victory text",
                    visualization = ScreenConditionVisualization.Text("Victory"),
                    isInError = true,
                ),
                bitmapProvider = { null },
                onClick = {},
                trailingContent = { Checkbox(checked = false, onCheckedChange = null) },
            )
        }
    }
}
