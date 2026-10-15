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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.brief

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.ScreenConditionThumbnail
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.ScreenConditionValues
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.previewImageCondition
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.ScreenConditionVisualization

/**
 * A screen condition in the brief panel, filling the space given to it. Its preview is on its side when it is wider
 * than tall, on its top otherwise.
 *
 * @param bitmapProvider loads the bitmap of an image condition, null if it can't be loaded.
 */
@Composable
internal fun ScreenConditionBriefCard(
    item: ScreenConditionUiItem,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxSize(),
        border = if (item.isInError) BorderStroke(ErrorBorderWidth, MaterialTheme.colorScheme.error) else null,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val thumbnailModifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)

            if (maxWidth > maxHeight) {
                Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    ScreenConditionThumbnail(
                        visualization = item.visualization,
                        bitmapProvider = bitmapProvider,
                        modifier = thumbnailModifier.fillMaxHeight().aspectRatio(1f),
                    )
                    VerticalDivider()
                    ScreenConditionDetails(
                        item = item,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1f).padding(horizontal = KlickrTheme.spacing.m),
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    ScreenConditionThumbnail(
                        visualization = item.visualization,
                        bitmapProvider = bitmapProvider,
                        modifier = thumbnailModifier.weight(1f).fillMaxWidth(),
                    )
                    HorizontalDivider()
                    ScreenConditionDetails(
                        item = item,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(KlickrTheme.spacing.xs),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenConditionDetails(item: ScreenConditionUiItem, textAlign: TextAlign, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs)) {
        Text(
            text = item.name,
            modifier = Modifier.fillMaxWidth(),
            style = KlickrTheme.typography.cardTitle,
            textAlign = textAlign,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        ScreenConditionValues(item = item, modifier = Modifier.fillMaxWidth())
    }
}

private val ErrorBorderWidth = 2.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScreenConditionBriefCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Column(
            modifier = Modifier.padding(KlickrTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            ScreenConditionBriefCard(
                item = previewScreenConditionItem(
                    name = "Reward button",
                    visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                    detectionTypeIcon = R.drawable.ic_detect_exact,
                    isInError = false,
                ),
                bitmapProvider = { null },
                onClick = {},
                modifier = Modifier.width(312.dp).height(80.dp),
            )
            ScreenConditionBriefCard(
                item = previewScreenConditionItem(
                    name = "Victory text",
                    visualization = ScreenConditionVisualization.Text("Victory"),
                    isInError = true,
                ),
                bitmapProvider = { null },
                onClick = {},
                modifier = Modifier.size(124.dp),
            )
        }
    }
}
