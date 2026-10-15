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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.ScreenConditionVisualization

/**
 * A preview of what a screen condition is looking for, centered in the available space.
 *
 * @param bitmapProvider loads the bitmap of an image condition, null if it can't be loaded.
 */
@Composable
internal fun ScreenConditionThumbnail(
    visualization: ScreenConditionVisualization,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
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

private sealed interface BitmapState {
    data object Loading : BitmapState
    data object Error : BitmapState
    data class Loaded(val bitmap: ImageBitmap) : BitmapState
}

private val ColorIndicatorSize = 40.dp
private val ColorIndicatorBorderWidth = 3.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScreenConditionThumbnailPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Row(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                ScreenConditionThumbnail(
                    visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                    bitmapProvider = { null },
                    modifier = Modifier.size(64.dp),
                )
                ScreenConditionThumbnail(
                    visualization = ScreenConditionVisualization.Color(android.graphics.Color.RED),
                    bitmapProvider = { null },
                    modifier = Modifier.size(64.dp),
                )
                ScreenConditionThumbnail(
                    visualization = ScreenConditionVisualization.Text("Victory"),
                    bitmapProvider = { null },
                    modifier = Modifier.size(64.dp),
                )
            }
        }
    }
}
