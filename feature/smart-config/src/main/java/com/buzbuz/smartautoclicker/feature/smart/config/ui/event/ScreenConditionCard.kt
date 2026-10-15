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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
        ScreenConditionThumbnail(
            visualization = item.visualization,
            bitmapProvider = bitmapProvider,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )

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

            ScreenConditionValues(
                item = item,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = KlickrTheme.spacing.xxs),
            )
        }
    }
}

private val ScreenConditionCardSize = 100.dp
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
