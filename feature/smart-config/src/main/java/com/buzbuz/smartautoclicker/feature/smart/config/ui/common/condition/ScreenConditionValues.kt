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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.ScreenConditionVisualization

/**
 * The detection values of a screen condition: should it be detected, its detection type and threshold. They all share
 * the width of the row equally.
 */
@Composable
internal fun ScreenConditionValues(
    item: ScreenConditionUiItem,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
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

private val ScreenConditionIconSize = 16.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScreenConditionValuesPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ScreenConditionValues(
                item = previewScreenConditionItem(
                    name = "Reward button",
                    visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                    detectionTypeIcon = R.drawable.ic_detect_exact,
                    isInError = false,
                ),
                modifier = Modifier
                    .width(120.dp)
                    .padding(KlickrTheme.spacing.s),
            )
        }
    }
}
