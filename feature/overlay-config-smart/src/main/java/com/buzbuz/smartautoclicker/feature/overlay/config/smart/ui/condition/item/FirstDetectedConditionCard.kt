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

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R

/**
 * The "first detected condition" choice, for a position on whichever screen condition is detected first. Laid out
 * like a [ScreenConditionWideCard].
 */
@Composable
internal fun FirstDetectedConditionCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WideConditionCard(
        onClick = onClick,
        modifier = modifier,
        thumbnail = {
            Icon(
                painter = painterResource(R.drawable.ic_screen_event),
                contentDescription = null,
                modifier = Modifier.size(IconSize),
            )
        },
    ) {
        WideConditionCardTitle(title = stringResource(R.string.item_condition_target_first_detected))
        // Smaller than the other descriptions: two lines of it must fit in the fixed card height.
        WideConditionCardDescription(
            description = stringResource(R.string.item_condition_target_first_detected_desc),
            maxLines = 2,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private val IconSize = 40.dp

@ComponentPreviews
@Composable
private fun FirstDetectedConditionCardPreview() {
    KlickrTheme(dynamicColor = false) {
        FirstDetectedConditionCard(onClick = {}, modifier = Modifier.padding(KlickrTheme.spacing.l))
    }
}
