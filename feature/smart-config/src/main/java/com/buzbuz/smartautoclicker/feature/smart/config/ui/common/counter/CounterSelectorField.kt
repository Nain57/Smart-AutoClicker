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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.counter

import android.content.res.Configuration

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNaturalDisplayString

/** The selected [counter], in error if there is none, selecting another one when clicked. */
@Composable
internal fun CounterSelectorField(
    counter: Counter?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (counter == null) {
        SelectorField(
            title = stringResource(R.string.field_counter_selection_title_empty),
            onClick = onClick,
            modifier = modifier,
            description = FieldDescription.Single(stringResource(R.string.field_counter_selection_desc_empty)),
            isError = true,
        )
    } else {
        SelectorField(
            title = counter.counterName,
            onClick = onClick,
            modifier = modifier,
            description = FieldDescription.Single(
                stringResource(
                    R.string.field_counter_selection_desc,
                    counter.defaultValue.toNaturalDisplayString(maxFractionDigits = 2),
                )
            ),
        )
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CounterSelectorFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(modifier = Modifier.padding(KlickrTheme.spacing.l)) {
                CounterSelectorField(
                    counter = Counter(counterName = "Score", defaultValue = 10.0, scenarioId = Identifier(id = 1L)),
                    onClick = {},
                )
                HorizontalFieldDivider()
                CounterSelectorField(counter = null, onClick = {})
            }
        }
    }
}
