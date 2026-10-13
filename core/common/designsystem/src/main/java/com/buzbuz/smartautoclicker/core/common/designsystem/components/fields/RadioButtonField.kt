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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Field selecting one option among several, with a radio button at its end.
 * Place the fields of the same choice in a parent with [Modifier.selectableGroup] for accessibility services.
 */
@Composable
fun RadioButtonField(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: FieldDescription? = null,
    enabled: Boolean = true,
) {
    FieldRow(
        modifier = modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        enabled = enabled,
        // The row handles the click: without onClick, the radio button doesn't reserve a minimum touch target size.
        trailing = { RadioButton(selected = selected, onClick = null) },
    ) {
        TitleAndDescription(title = title, description = description)
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RadioButtonFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(modifier = Modifier.padding(KlickrTheme.spacing.l).selectableGroup()) {
                var selectedIndex by remember { mutableIntStateOf(0) }
                RadioButtonField(
                    title = "First option",
                    selected = selectedIndex == 0,
                    onClick = { selectedIndex = 0 },
                    description = FieldDescription.Single("Option description"),
                )
                RadioButtonField(
                    title = "Second option",
                    selected = selectedIndex == 1,
                    onClick = { selectedIndex = 1 },
                )
                RadioButtonField(
                    title = "Disabled option",
                    selected = false,
                    onClick = {},
                    enabled = false,
                )
            }
        }
    }
}
