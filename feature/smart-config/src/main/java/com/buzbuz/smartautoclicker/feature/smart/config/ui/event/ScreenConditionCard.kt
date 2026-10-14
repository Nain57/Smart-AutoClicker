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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.event

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.smart.config.R

/**
 * A screen condition of an event, with a preview of what is detected.
 *
 * @param bitmapProvider loads the bitmap of an image condition, null if it can't be loaded.
 */
@Composable
internal fun ScreenConditionCard(
    item: ScreenConditionUiItem,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.size(ScreenConditionCardSize),
        border =
            if (item.isInError) BorderStroke(ErrorBorderWidth, MaterialTheme.colorScheme.error)
            else CardDefaults.outlinedCardBorder(),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            ScreenConditionVisualization(item.visualization, bitmapProvider)
        }

        HorizontalDivider()

        Column(modifier = Modifier.padding(vertical = KlickrTheme.spacing.xxs)) {
            Text(
                text = item.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KlickrTheme.spacing.s),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = KlickrTheme.spacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScreenConditionValue { ScreenConditionIcon(item.shouldBeDetectedIcon) }
                item.detectionTypeIcon?.let { icon -> ScreenConditionValue { ScreenConditionIcon(icon) } }
                ScreenConditionValue {
                    Text(
                        text = item.thresholdText,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenConditionVisualization(
    visualization: ScreenConditionVisualization,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
) {
    when (visualization) {
        is ScreenConditionVisualization.Color -> Box(
            modifier = Modifier
                .size(ColorIndicatorSize)
                .border(ColorIndicatorBorderWidth, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                .padding(ColorIndicatorBorderWidth)
                .background(Color(visualization.color), CircleShape),
        )

        is ScreenConditionVisualization.Image -> ScreenConditionBitmap(visualization.condition, bitmapProvider)

        is ScreenConditionVisualization.Text -> Text(
            text = visualization.text,
            modifier = Modifier.padding(KlickrTheme.spacing.xs),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScreenConditionBitmap(
    condition: ScreenCondition.Image,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
) {
    val bitmapState by produceState<BitmapState>(BitmapState.Loading, condition.path) {
        value = bitmapProvider(condition)
            ?.let { bitmap -> BitmapState.Loaded(bitmap.asImageBitmap()) }
            ?: BitmapState.Error
    }

    when (val state = bitmapState) {
        BitmapState.Loading -> Unit

        BitmapState.Error -> Icon(
            painter = painterResource(R.drawable.ic_cancel),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )

        is BitmapState.Loaded -> Image(
            bitmap = state.bitmap,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

/** One of the values below the condition name, all of them sharing the width of the card equally. */
@Composable
private fun RowScope.ScreenConditionValue(content: @Composable () -> Unit) {
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        content()
    }
}

@Composable
private fun ScreenConditionIcon(icon: Int) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(ScreenConditionIconSize),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private sealed interface BitmapState {
    data object Loading : BitmapState
    data object Error : BitmapState
    data class Loaded(val bitmap: ImageBitmap) : BitmapState
}

private val ScreenConditionCardSize = 100.dp
private val ScreenConditionIconSize = 16.dp
private val ColorIndicatorSize = 40.dp
private val ColorIndicatorBorderWidth = 3.dp
private val ErrorBorderWidth = 2.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScreenConditionCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Row(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                ScreenConditionCard(
                    item = previewScreenConditionItem(
                        name = "Reward button",
                        visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                        detectionTypeIcon = R.drawable.ic_detect_exact,
                        isInError = false,
                    ),
                    bitmapProvider = { null },
                    onClick = {},
                )
                ScreenConditionCard(
                    item = previewScreenConditionItem(
                        name = "Red pixel",
                        visualization = ScreenConditionVisualization.Color(android.graphics.Color.RED),
                        isInError = false,
                    ),
                    bitmapProvider = { null },
                    onClick = {},
                )
                ScreenConditionCard(
                    item = previewScreenConditionItem(
                        name = "Victory text",
                        visualization = ScreenConditionVisualization.Text("Victory"),
                        isInError = true,
                    ),
                    bitmapProvider = { null },
                    onClick = {},
                )
            }
        }
    }
}

internal fun previewScreenConditionItem(
    name: String,
    visualization: ScreenConditionVisualization,
    isInError: Boolean,
    detectionTypeIcon: Int? = null,
): ScreenConditionUiItem =
    ScreenConditionUiItem(
        id = Identifier(id = name.hashCode().toLong()),
        name = name,
        shouldBeDetectedIcon = R.drawable.ic_confirm,
        detectionTypeIcon = detectionTypeIcon,
        thresholdText = "4%",
        visualization = visualization,
        isInError = isInError,
    )

private fun previewImageCondition(): ScreenCondition.Image =
    ScreenCondition.Image(
        id = Identifier(id = 1L),
        eventId = Identifier(id = 1L),
        name = "Reward button",
        threshold = 4,
        shouldBeDetected = true,
        priority = 0,
        path = "",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )
