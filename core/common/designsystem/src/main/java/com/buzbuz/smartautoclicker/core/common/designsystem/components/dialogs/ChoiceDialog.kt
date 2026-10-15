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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ChoiceListItem
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Dialog displaying a short, fixed list of [choices], separated by dividers. Each choice is drawn by [choiceContent],
 * usually a [ChoiceListItem].
 */
@Composable
fun <T> ChoiceDialog(
    title: String,
    choices: List<T>,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
    choiceContent: @Composable (T) -> Unit,
) {
    DialogScaffold(
        title = title,
        onDismissClick = onDismissClick,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            choices.forEachIndexed { index, choice ->
                if (index > 0) HorizontalDivider()
                choiceContent(choice)
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ChoiceDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ChoiceDialog(
            title = "Dialog title",
            choices = listOf("First", "Second", "Third"),
            onDismissClick = {},
        ) { choice ->
            ChoiceListItem(
                title = choice,
                description = "Description of the $choice choice",
                onClick = {},
                icon = { Icon(painterResource(R.drawable.ds_ic_finger), contentDescription = null) },
            )
        }
    }
}
