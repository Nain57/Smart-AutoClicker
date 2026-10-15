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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.text.alphabet

import android.content.res.Configuration

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/** An alphabet in the lists of the [AlphabetActivity]. Clicking it downloads or selects it, depending on its state. */
@Composable
internal fun AlphabetListItem(
    item: AlphabetModelUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isClickable = item.state is AlphabetModelState.Downloadable || item.state is AlphabetModelState.Selectable

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = isClickable, role = Role.Button, onClick = onClick)
                .heightIn(min = KlickrTheme.dimensions.itemHeightBig)
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.s),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xxs),
            ) {
                Text(text = stringResource(item.name), style = KlickrTheme.typography.listItemTitle)
                Text(
                    text = stringResource(item.description),
                    style = KlickrTheme.typography.listItemDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier.size(KlickrTheme.dimensions.minTouchTarget),
                contentAlignment = Alignment.Center,
            ) {
                AlphabetModelStateIndicator(state = item.state, onClick = onClick)
            }
        }

        HorizontalDivider()
    }
}

@Composable
private fun AlphabetModelStateIndicator(state: AlphabetModelState, onClick: () -> Unit) {
    when (state) {
        AlphabetModelState.Downloadable ->
            ActionIconButton(
                icon = R.drawable.ic_download,
                contentDescription = null,
                onClick = onClick,
                style = IconButtonStyle.FilledTonal,
            )

        is AlphabetModelState.Downloading ->
            Text(text = "${state.progress}%", style = KlickrTheme.typography.listItemTitle)

        AlphabetModelState.Installed ->
            Icon(painter = painterResource(R.drawable.ic_confirm), contentDescription = null)

        is AlphabetModelState.Selectable ->
            RadioButton(selected = state.selected, onClick = onClick)
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AlphabetListItemPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                listOf(
                    AlphabetModelState.Selectable(selected = true),
                    AlphabetModelState.Selectable(selected = false),
                    AlphabetModelState.Installed,
                    AlphabetModelState.Downloading(progress = 42),
                    AlphabetModelState.Downloadable,
                ).forEach { state ->
                    AlphabetListItem(
                        item = AlphabetModelUiState(
                            alphabet = OCRAlphabet.LATIN,
                            name = R.string.item_alphabet_name_latin,
                            description = R.string.item_alphabet_name_latin_desc,
                            state = state,
                        ),
                        onClick = {},
                    )
                }
            }
        }
    }
}
