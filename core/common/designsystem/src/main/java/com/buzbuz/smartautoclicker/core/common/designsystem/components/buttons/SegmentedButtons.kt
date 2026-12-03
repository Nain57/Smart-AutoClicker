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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.zIndex

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/** Content of one button of [SegmentedButtons]. At least one of [text] or [icon] must be set. */
@Immutable
data class SegmentedButtonItem(
    val text: String? = null,
    @param:DrawableRes val icon: Int? = null,
    val contentDescription: String? = null,
) {
    init {
        require(text != null || icon != null) { "SegmentedButtonItem must have a text or an icon" }
    }
}

/**
 * Row of buttons where at most one is selected.
 *
 * @param selectionRequired true to prevent the user from unselecting the selected button.
 * @param onSelectionChange called with the newly selected index, or null when the selected button is unselected.
 * @param itemModifier modifier applied to each button, to track the position of a button for example.
 */
@Composable
fun SegmentedButtons(
    items: List<SegmentedButtonItem>,
    selectedIndex: Int?,
    onSelectionChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    selectionRequired: Boolean = true,
    enabled: Boolean = true,
    itemModifier: (index: Int) -> Modifier = { Modifier },
) {
    KlickrSegmentedButtonRow(modifier = modifier) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex

            KlickrSegmentedButton(
                selected = selected,
                onClick = {
                    when {
                        !selected -> onSelectionChange(index)
                        !selectionRequired -> onSelectionChange(null)
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index, items.size),
                modifier = itemModifier(index),
                enabled = enabled,
                colors = klickrSegmentedButtonColors(),
                label = { SegmentedButtonLabel(item) },
            )
        }
    }
}

/**
 * Compact replacement for the Material3 segmented button row: the Material one enforces a 40dp height, a 48dp touch
 * target and reserves room for a selection icon, making it too large for the dialogs.
 */
@Composable
internal fun KlickrSegmentedButtonRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .selectableGroup()
            .width(IntrinsicSize.Min)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(-SegmentedButtonDefaults.BorderWidth),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun RowScope.KlickrSegmentedButton(
    selected: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    colors: SegmentedButtonColors,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val containerColor = when {
        enabled && selected -> colors.activeContainerColor
        enabled -> colors.inactiveContainerColor
        selected -> colors.disabledActiveContainerColor
        else -> colors.disabledInactiveContainerColor
    }
    val contentColor = when {
        enabled && selected -> colors.activeContentColor
        enabled -> colors.inactiveContentColor
        selected -> colors.disabledActiveContentColor
        else -> colors.disabledInactiveContentColor
    }
    val borderColor = when {
        enabled && selected -> colors.activeBorderColor
        enabled -> colors.inactiveBorderColor
        selected -> colors.disabledActiveBorderColor
        else -> colors.disabledInactiveBorderColor
    }

    Box(
        modifier = modifier
            .weight(1f)
            .fillMaxHeight()
            .zIndex(if (selected) 1f else 0f)
            .defaultMinSize(
                minWidth = KlickrTheme.dimensions.segmentedButtonMinWidth,
                minHeight = KlickrTheme.dimensions.segmentedButtonHeight,
            )
            .clip(shape)
            .background(containerColor)
            .border(SegmentedButtonDefaults.borderStroke(borderColor), shape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = KlickrTheme.spacing.s, vertical = KlickrTheme.spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalTextStyle provides MaterialTheme.typography.labelLarge,
        ) {
            label()
        }
    }
}

/**
 * Selected buttons are filled with the primary color, unselected ones are transparent.
 * Disabled selected buttons stay readable but muted, to show a value that is decided elsewhere.
 */
@Composable
internal fun klickrSegmentedButtonColors(isError: Boolean = false): SegmentedButtonColors =
    SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.primary,
        activeContentColor = MaterialTheme.colorScheme.onPrimary,
        inactiveContainerColor = Color.Transparent,
        inactiveContentColor =
            if (isError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface,
        disabledActiveContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        disabledActiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

@Composable
internal fun SegmentedButtonLabel(item: SegmentedButtonItem) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (item.icon != null) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = item.contentDescription,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
        }

        if (item.icon != null && item.text != null) {
            Spacer(Modifier.width(KlickrTheme.spacing.xs))
        }

        if (item.text != null) {
            Text(text = item.text)
        }
    }
}

@ComponentPreviews
@Composable
private fun SegmentedButtonsPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                var textSelection by remember { mutableStateOf<Int?>(0) }
                SegmentedButtons(
                    items = listOf(SegmentedButtonItem(text = "AND"), SegmentedButtonItem(text = "OR")),
                    selectedIndex = textSelection,
                    onSelectionChange = { textSelection = it },
                )

                var iconSelection by remember { mutableStateOf<Int?>(null) }
                SegmentedButtons(
                    items = listOf(
                        SegmentedButtonItem(icon = R.drawable.ds_ic_add),
                        SegmentedButtonItem(icon = R.drawable.ds_ic_finger),
                        SegmentedButtonItem(icon = R.drawable.ds_ic_chevron_right),
                    ),
                    selectedIndex = iconSelection,
                    onSelectionChange = { iconSelection = it },
                    selectionRequired = false,
                )

                SegmentedButtons(
                    items = listOf(SegmentedButtonItem(text = "AND"), SegmentedButtonItem(text = "OR")),
                    selectedIndex = 1,
                    onSelectionChange = {},
                    enabled = false,
                )
            }
        }
    }
}
