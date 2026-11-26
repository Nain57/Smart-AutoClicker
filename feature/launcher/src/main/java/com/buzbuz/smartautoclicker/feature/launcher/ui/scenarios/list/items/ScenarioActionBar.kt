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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.launcher.R

/**
 * Actions on a scenario: `rename | copy | tile | delete`.
 *
 * @param isTileScenario true if this scenario is bound to a Quick Settings tile.
 */
@Composable
internal fun ScenarioActionBar(
    isTileScenario: Boolean,
    onRenameClick: () -> Unit,
    onCopyClick: () -> Unit,
    onTileClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
    ) {
        ScenarioAction(
            icon = R.drawable.ic_edit,
            text = stringResource(R.string.button_scenario_rename),
            onClick = onRenameClick,
            modifier = Modifier.weight(1f),
        )
        ScenarioAction(
            icon = R.drawable.ds_ic_copy,
            text = stringResource(R.string.button_scenario_copy),
            onClick = onCopyClick,
            modifier = Modifier.weight(1f),
        )
        ScenarioAction(
            icon = if (isTileScenario) R.drawable.ic_toggle_on else R.drawable.ic_toggle_off,
            text = stringResource(R.string.button_scenario_tile),
            onClick = onTileClick,
            modifier = Modifier
                .weight(1f)
                .semantics { selected = isTileScenario },
            pillColor = if (isTileScenario) colors.primary else colors.surfaceContainerHighest,
            iconColor = if (isTileScenario) colors.onPrimary else colors.onSurface,
        )
        ScenarioAction(
            icon = R.drawable.ds_ic_delete,
            text = stringResource(R.string.button_scenario_delete),
            onClick = onDeleteClick,
            modifier = Modifier.weight(1f),
            iconColor = colors.error,
            textColor = colors.error,
        )
    }
}

/** An action: its icon in a pill, with its label below. */
@Composable
private fun ScenarioAction(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pillColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    iconColor: Color = MaterialTheme.colorScheme.onSurface,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = KlickrTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(width = PillWidth, height = PillHeight)
                .clip(CircleShape)
                .background(pillColor)
                .indication(interactionSource, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(PillIconSize),
                tint = iconColor,
            )
        }

        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val PillWidth = 56.dp
private val PillHeight = 32.dp
private val PillIconSize = 20.dp

@ComponentPreviews
@Composable
private fun ScenarioActionBarPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                listOf(false, true).forEach { isTileScenario ->
                    ScenarioActionBar(
                        isTileScenario = isTileScenario,
                        onRenameClick = {},
                        onCopyClick = {},
                        onTileClick = {},
                        onDeleteClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
