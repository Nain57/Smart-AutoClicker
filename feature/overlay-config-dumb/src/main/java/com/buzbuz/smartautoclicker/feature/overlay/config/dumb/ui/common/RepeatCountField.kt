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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MAX_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.Repeatable
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R

/** The repeat count of a dumb scenario or action, that can be set to infinite. */
@Composable
internal fun RepeatCountField(
    state: InfiniteValueUiState,
    onValueChanged: (String) -> Unit,
    onInfiniteClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InfiniteValueField(
        state = state,
        label = stringResource(R.string.input_field_label_repeat_count),
        maxLength = REPEAT_COUNT_MAX_LENGTH,
        onValueChanged = onValueChanged,
        onInfiniteClicked = onInfiniteClicked,
        modifier = modifier,
    )
}

/** @return the state of the [RepeatCountField] for this repeatable. */
internal fun Repeatable.toRepeatCountUiState(): InfiniteValueUiState =
    InfiniteValueUiState(
        value = repeatCount.toString(),
        isInError = !isRepeatInfinite && !isRepeatCountValid(),
        isInfinite = isRepeatInfinite,
    )

private val REPEAT_COUNT_MAX_LENGTH = REPEAT_COUNT_MAX_VALUE.toString().length

@ComponentPreviews
@Composable
private fun RepeatCountFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            RepeatCountField(
                state = InfiniteValueUiState(value = "0", isInError = true, isInfinite = false),
                onValueChanged = {},
                onInfiniteClicked = {},
            )
        }
    }
}
