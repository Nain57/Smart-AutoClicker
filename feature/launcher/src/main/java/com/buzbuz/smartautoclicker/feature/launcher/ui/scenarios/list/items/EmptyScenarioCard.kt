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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState

/** Card of a scenario without any action/event: `[type icon] name [delete] [start]`. */
@Composable
internal fun EmptyScenarioCard(
    item: ScenarioListUiState.Item.ScenarioItem.Empty,
    onStartClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = KlickrTheme.spacing.l,
            end = KlickrTheme.spacing.m,
            top = KlickrTheme.spacing.s,
            bottom = KlickrTheme.spacing.s,
        ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScenarioName(
                typeIcon = if (item.scenario is DumbScenario) R.drawable.ic_dumb else R.drawable.ic_smart,
                name = item.displayName,
                modifier = Modifier.weight(1f),
            )
            ActionIconButton(
                icon = R.drawable.ds_ic_delete,
                contentDescription = stringResource(R.string.dialog_title_delete_scenario),
                onClick = onDeleteClick,
            )
            Spacer(Modifier.width(KlickrTheme.spacing.s))
            ActionIconButton(
                icon = R.drawable.ic_play_arrow,
                contentDescription = stringResource(R.string.content_desc_play_pause_scenario),
                onClick = onStartClick,
                style = IconButtonStyle.Filled,
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun EmptyScenarioCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            EmptyScenarioCard(
                item = previewEmptyScenarioItem(id = 1, name = "My new scenario"),
                onStartClick = {},
                onDeleteClick = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(KlickrTheme.spacing.l),
            )
        }
    }
}
