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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.counter.config

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R

/**
 * A counter of the [CountersConfigDialog]: its name and description, and once expanded, its starting value, its
 * references and the delete button.
 *
 * @param interactionsEnabled false to disable the fields and buttons, the card itself stays clickable.
 * @param onCancelReplacementClicked called when the user clicks on the counter selected for replacement.
 */
@Composable
internal fun CounterConfigListItem(
    item: CounterUiItem,
    interactionsEnabled: Boolean,
    onClick: () -> Unit,
    onExpandCollapseClicked: () -> Unit,
    onStartingValueChanged: (String) -> Unit,
    onWrittenByClicked: () -> Unit,
    onReadByClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onCancelReplacementClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Box {
            Column {
                Header(item = item, onExpandCollapseClicked = onExpandCollapseClicked)

                AnimatedVisibility(visible = item.isExpanded) {
                    ExpandedContent(
                        item = item,
                        enabled = interactionsEnabled,
                        onStartingValueChanged = onStartingValueChanged,
                        onWrittenByClicked = onWrittenByClicked,
                        onReadByClicked = onReadByClicked,
                        onDeleteClicked = onDeleteClicked,
                    )
                }
            }

            if (item.isSelectedForReplacement) {
                ReplaceByOverlay(
                    onClick = onCancelReplacementClicked,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

@Composable
private fun Header(item: CounterUiItem, onExpandCollapseClicked: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = KlickrTheme.typography.listItemTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.description,
                style = KlickrTheme.typography.listItemDescription,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        VerticalDivider(modifier = Modifier.padding(vertical = KlickrTheme.spacing.s))

        ActionIconButton(
            icon = if (item.isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down,
            contentDescription = null,
            onClick = onExpandCollapseClicked,
        )
    }
}

@Composable
private fun ExpandedContent(
    item: CounterUiItem,
    enabled: Boolean,
    onStartingValueChanged: (String) -> Unit,
    onWrittenByClicked: () -> Unit,
    onReadByClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(top = KlickrTheme.spacing.s),
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
    ) {
        TextInputField(
            value = item.startingValue,
            onValueChange = onStartingValueChanged,
            label = stringResource(R.string.field_label_counter_starting_value),
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
            IconTextButton(
                icon = R.drawable.ic_write,
                text = item.writtenByText,
                onClick = onWrittenByClicked,
                modifier = Modifier.weight(1f),
                style = IconTextButtonStyle.FilledTonal,
                enabled = enabled && item.writtenByEnabled,
            )
            IconTextButton(
                icon = R.drawable.ic_read,
                text = item.readByText,
                onClick = onReadByClicked,
                modifier = Modifier.weight(1f),
                style = IconTextButtonStyle.FilledTonal,
                enabled = enabled && item.readByEnabled,
            )
        }

        IconTextButton(
            icon = R.drawable.ic_delete,
            text = item.deleteText,
            onClick = onDeleteClicked,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled && item.deleteEnabled,
        )
    }
}

@Composable
private fun ReplaceByOverlay(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = REPLACE_BY_OVERLAY_ALPHA))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = stringResource(R.string.message_replace_by), style = KlickrTheme.typography.listItemTitle)
    }
}

private const val REPLACE_BY_OVERLAY_ALPHA = 0.85f

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CounterConfigListItemPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                listOf(
                    previewCounterItem(name = "Collapsed", isExpanded = false, isSelectedForReplacement = false),
                    previewCounterItem(name = "Expanded", isExpanded = true, isSelectedForReplacement = false),
                    previewCounterItem(name = "Replaced", isExpanded = true, isSelectedForReplacement = true),
                ).forEach { item ->
                    CounterConfigListItem(
                        item = item,
                        interactionsEnabled = !item.isSelectedForReplacement,
                        onClick = {},
                        onExpandCollapseClicked = {},
                        onStartingValueChanged = {},
                        onWrittenByClicked = {},
                        onReadByClicked = {},
                        onDeleteClicked = {},
                        onCancelReplacementClicked = {},
                    )
                }
            }
        }
    }
}

internal fun previewCounterItem(name: String, isExpanded: Boolean, isSelectedForReplacement: Boolean): CounterUiItem =
    CounterUiItem(
        name = name,
        description = if (isExpanded) "This counter is referenced 3 times." else "This counter is referenced 3 times. (2)",
        isExpanded = isExpanded,
        startingValue = "2",
        writtenByText = "2 write",
        writtenByEnabled = true,
        readByText = "1 read",
        readByEnabled = true,
        deleteText = "Replace and delete",
        deleteEnabled = true,
        isReferenced = true,
        isSelectedForReplacement = isSelectedForReplacement,
    )
