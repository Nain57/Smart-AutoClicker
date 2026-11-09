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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * Card of a scenario that can be started: `[type icon] name [expand/collapse]`, with its details when [expanded].
 *
 * When [showExportCheckbox] is true, the user is selecting the scenarios to export: the details can't be expanded and
 * clicking the card toggles its selection.
 *
 * @param details the statistics of the scenario, displayed next to the copy and delete buttons.
 */
@Composable
internal fun ScenarioCard(
    @DrawableRes typeIcon: Int,
    name: String,
    expanded: Boolean,
    showExportCheckbox: Boolean,
    checkedForExport: Boolean,
    onStartClick: () -> Unit,
    onExpandCollapseClick: () -> Unit,
    onExportClick: () -> Unit,
    onCopyClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    details: @Composable ColumnScope.() -> Unit,
) {
    ContentCard(
        modifier = modifier,
        onClick = if (showExportCheckbox) onExportClick else onStartClick,
        contentPadding = PaddingValues(
            start = KlickrTheme.spacing.l,
            end = KlickrTheme.spacing.s,
            top = KlickrTheme.spacing.s,
            bottom = KlickrTheme.spacing.s,
        ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScenarioName(typeIcon = typeIcon, name = name, modifier = Modifier.weight(1f))

            if (showExportCheckbox) {
                RadioButton(selected = checkedForExport, onClick = onExportClick)
            } else {
                VerticalDivider(
                    modifier = Modifier
                        .height(KlickrTheme.dimensions.iconButtonIconSize)
                        .padding(horizontal = KlickrTheme.spacing.xs),
                )
                ActionIconButton(
                    icon = if (expanded) R.drawable.ds_ic_chevron_up else R.drawable.ds_ic_chevron_down,
                    contentDescription = null,
                    onClick = onExpandCollapseClick,
                )
            }
        }

        AnimatedVisibility(visible = expanded && !showExportCheckbox) {
            Row(
                modifier = Modifier.padding(end = KlickrTheme.spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = KlickrTheme.spacing.s),
                    verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
                    content = details,
                )

                Spacer(Modifier.width(KlickrTheme.spacing.l))

                Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
                    ActionIconButton(
                        icon = R.drawable.ds_ic_copy,
                        contentDescription = stringResource(R.string.content_desc_copy_button),
                        onClick = onCopyClick,
                        style = IconButtonStyle.FilledTonal,
                    )
                    ActionIconButton(
                        icon = R.drawable.ds_ic_delete,
                        contentDescription = stringResource(R.string.dialog_title_delete_scenario),
                        onClick = onDeleteClick,
                        style = IconButtonStyle.FilledTonal,
                    )
                }
            }
        }
    }
}

/** The name of a scenario, after the icon of its type. */
@Composable
internal fun ScenarioName(
    @DrawableRes typeIcon: Int,
    name: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(typeIcon),
            contentDescription = null,
            modifier = Modifier.size(KlickrTheme.dimensions.iconButtonIconSize),
        )
        Spacer(Modifier.width(KlickrTheme.spacing.s))
        Text(
            text = name,
            style = KlickrTheme.typography.cardTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A statistic of a scenario: `[icon] text`. */
@Composable
internal fun ScenarioStat(
    @DrawableRes icon: Int,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(StatIconSize))
        Spacer(Modifier.width(KlickrTheme.spacing.xs))
        Text(text = text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Width of the first statistic of a row, aligning the second one of all rows. */
internal val ScenarioStatFirstColumnWidth = 72.dp

private val StatIconSize = 20.dp

@ComponentPreviews
@Composable
private fun ScenarioCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                listOf(false to false, true to false, false to true).forEach { (expanded, exporting) ->
                    ScenarioCard(
                        typeIcon = R.drawable.ic_smart,
                        name = "My cool scenario",
                        expanded = expanded,
                        showExportCheckbox = exporting,
                        checkedForExport = true,
                        onStartClick = {},
                        onExpandCollapseClick = {},
                        onExportClick = {},
                        onCopyClick = {},
                        onDeleteClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ScenarioStat(icon = R.drawable.ic_most_used, text = "42")
                    }
                }
            }
        }
    }
}
