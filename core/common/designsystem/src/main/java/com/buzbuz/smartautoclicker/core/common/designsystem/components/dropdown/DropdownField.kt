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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Read only field selecting one of [items] in a dropdown menu.
 *
 * @param itemModifier modifier applied to each menu entry, to track the position of an entry for example.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T : DropdownItem> DropdownField(
    items: List<T>,
    selectedItem: T?,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    itemModifier: (T) -> Modifier = { Modifier },
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = enabled && it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedItem?.let { stringResource(it.title) } ?: "",
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled),
            enabled = enabled,
            readOnly = true,
            singleLine = true,
            label = label?.let { { Text(text = it) } },
            leadingIcon = selectedItem?.icon?.let { icon -> { Icon(painterResource(icon), contentDescription = null) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            supportingText = selectedItem?.helperText?.let { helper -> { Text(text = stringResource(helper)) } },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(item.title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    onClick = {
                        expanded = false
                        onItemSelected(item)
                    },
                    modifier = itemModifier(item),
                    leadingIcon = item.icon?.let { icon -> { Icon(painterResource(icon), contentDescription = null) } },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DropdownFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                var timeUnit by remember { mutableStateOf<TimeUnitDropdownItem>(TimeUnitDropdownItem.Seconds) }
                DropdownField(
                    items = timeUnitDropdownItems,
                    selectedItem = timeUnit,
                    onItemSelected = { timeUnit = it },
                    label = stringResource(R.string.ds_dropdown_label_time_unit),
                )

                val itemsWithIcons = listOf(
                    DropdownItem(
                        title = R.string.ds_dropdown_label_time_unit_ms,
                        helperText = R.string.ds_content_desc_clear_text,
                        icon = R.drawable.ds_ic_finger,
                    ),
                    DropdownItem(title = R.string.ds_dropdown_label_time_unit_h, icon = R.drawable.ds_ic_add),
                )
                var selected by remember { mutableStateOf(itemsWithIcons.first()) }
                DropdownField(
                    items = itemsWithIcons,
                    selectedItem = selected,
                    onItemSelected = { selected = it },
                    label = "With icons and helper text",
                )

                DropdownField(
                    items = timeUnitDropdownItems,
                    selectedItem = TimeUnitDropdownItem.Minutes,
                    onItemSelected = {},
                    label = "Disabled",
                    enabled = false,
                )
            }
        }
    }
}
