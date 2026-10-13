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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Selector for the fingers of a gesture, with a trailing button to add a finger until [MAX_FINGER_COUNT] is reached.
 *
 * @param fingersInError indexes of the fingers to display in error when they are not selected.
 */
@Composable
fun FingerSelector(
    fingerCount: Int,
    selectedIndex: Int,
    onFingerClick: (index: Int) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    fingersInError: Set<Int> = emptySet(),
    addContentDescription: String? = null,
) {
    require(fingerCount in 1..MAX_FINGER_COUNT) { "Finger count must be in 1..$MAX_FINGER_COUNT" }

    val canAddFinger = fingerCount < MAX_FINGER_COUNT
    val buttonCount = if (canAddFinger) fingerCount + 1 else fingerCount

    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        repeat(fingerCount) { index ->
            SegmentedButton(
                selected = index == selectedIndex,
                onClick = { onFingerClick(index) },
                shape = SegmentedButtonDefaults.itemShape(index, buttonCount),
                colors = klickrSegmentedButtonColors(isError = index in fingersInError),
                icon = {},
                label = { SegmentedButtonLabel(SegmentedButtonItem(text = "${index + 1}", icon = R.drawable.ds_ic_finger)) },
            )
        }

        if (canAddFinger) {
            SegmentedButton(
                selected = false,
                onClick = onAddClick,
                shape = SegmentedButtonDefaults.itemShape(fingerCount, buttonCount),
                colors = klickrSegmentedButtonColors(),
                icon = {},
                label = {
                    SegmentedButtonLabel(
                        SegmentedButtonItem(icon = R.drawable.ds_ic_add, contentDescription = addContentDescription)
                    )
                },
            )
        }
    }
}

const val MAX_FINGER_COUNT = 5

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FingerSelectorPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                var fingerCount by remember { mutableIntStateOf(2) }
                var selectedIndex by remember { mutableIntStateOf(0) }
                FingerSelector(
                    fingerCount = fingerCount,
                    selectedIndex = selectedIndex,
                    onFingerClick = { selectedIndex = it },
                    onAddClick = { fingerCount++ },
                )

                FingerSelector(
                    fingerCount = 3,
                    selectedIndex = 0,
                    onFingerClick = {},
                    onAddClick = {},
                    fingersInError = setOf(0, 2),
                )

                FingerSelector(
                    fingerCount = MAX_FINGER_COUNT,
                    selectedIndex = 4,
                    onFingerClick = {},
                    onAddClick = {},
                )
            }
        }
    }
}
