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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.fields

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtonItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SegmentedButtons
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Field with [SegmentedButtons] at its end. Replaces both the dual state text and the multi state fields.
 *
 * @param itemModifier modifier applied to each button, to track the position of a button for example.
 */
@Composable
fun SegmentedButtonsField(
    title: String,
    items: List<SegmentedButtonItem>,
    selectedIndex: Int?,
    onSelectionChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    description: FieldDescription? = null,
    selectionRequired: Boolean = true,
    enabled: Boolean = true,
    itemModifier: (index: Int) -> Modifier = { Modifier },
) {
    FieldRow(
        modifier = modifier,
        trailing = {
            SegmentedButtons(
                items = items,
                selectedIndex = selectedIndex,
                onSelectionChange = onSelectionChange,
                modifier = Modifier.padding(vertical = KlickrTheme.spacing.s),
                selectionRequired = selectionRequired,
                enabled = enabled,
                itemModifier = itemModifier,
            )
        },
    ) {
        TitleAndDescription(title = title, description = description)
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SegmentedButtonsFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(modifier = Modifier.padding(KlickrTheme.spacing.l)) {
                val operatorDescriptions = listOf(
                    "All conditions must be fulfilled",
                    "Only one condition must be fulfilled, the first one found stops the detection",
                )
                var operator by remember { mutableStateOf<Int?>(1) }
                SegmentedButtonsField(
                    title = "Text buttons",
                    items = listOf(SegmentedButtonItem(text = "AND"), SegmentedButtonItem(text = "OR")),
                    selectedIndex = operator,
                    onSelectionChange = { operator = it },
                    description = FieldDescription.Stable(operatorDescriptions, operator ?: 0),
                )

                HorizontalFieldDivider()

                var iconSelection by remember { mutableStateOf<Int?>(null) }
                SegmentedButtonsField(
                    title = "Icon buttons",
                    items = listOf(
                        SegmentedButtonItem(icon = R.drawable.ds_ic_add),
                        SegmentedButtonItem(icon = R.drawable.ds_ic_finger),
                        SegmentedButtonItem(icon = R.drawable.ds_ic_chevron_right),
                    ),
                    selectedIndex = iconSelection,
                    onSelectionChange = { iconSelection = it },
                    description = FieldDescription.Single("Selection not required"),
                    selectionRequired = false,
                )
            }
        }
    }
}
