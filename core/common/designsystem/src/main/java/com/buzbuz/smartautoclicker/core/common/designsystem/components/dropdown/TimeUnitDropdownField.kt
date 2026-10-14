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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * Field selecting the time unit of a duration.
 *
 * @param units the units visible to the user, from the smallest to the largest. Use the same list with
 *              [findAppropriateTimeUnit] to select a unit the user can see.
 */
@Composable
fun TimeUnitDropdownField(
    selectedUnit: TimeUnitDropdownItem,
    onUnitSelected: (TimeUnitDropdownItem) -> Unit,
    modifier: Modifier = Modifier,
    units: List<TimeUnitDropdownItem> = timeUnitDropdownItems,
    label: String = stringResource(R.string.ds_dropdown_label_time_unit),
    enabled: Boolean = true,
) {
    DropdownField(
        items = units,
        selectedItem = selectedUnit,
        onItemSelected = onUnitSelected,
        modifier = modifier,
        label = label,
        enabled = enabled,
    )
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TimeUnitDropdownFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                var allUnitsSelection by remember { mutableStateOf<TimeUnitDropdownItem>(TimeUnitDropdownItem.Hours) }
                TimeUnitDropdownField(
                    selectedUnit = allUnitsSelection,
                    onUnitSelected = { allUnitsSelection = it },
                )

                var restrictedSelection by remember { mutableStateOf<TimeUnitDropdownItem>(TimeUnitDropdownItem.Seconds) }
                TimeUnitDropdownField(
                    selectedUnit = restrictedSelection,
                    onUnitSelected = { restrictedSelection = it },
                    units = listOf(TimeUnitDropdownItem.Seconds, TimeUnitDropdownItem.Minutes),
                    label = "Seconds and minutes only",
                )
            }
        }
    }
}
