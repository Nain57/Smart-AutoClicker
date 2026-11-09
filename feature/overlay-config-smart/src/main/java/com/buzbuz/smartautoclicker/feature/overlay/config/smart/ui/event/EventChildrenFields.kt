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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.Chevron
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.item.EventActionCard

/** A field displayed instead of the children of the event when there is none, always in error. */
@Composable
internal fun EmptyChildrenField(title: String, description: String, onClick: () -> Unit, modifier: Modifier) {
    SelectorField(
        title = title,
        onClick = onClick,
        modifier = modifier,
        description = FieldDescription.Single(description),
        isError = true,
    )
}

/** The children of the event, scrolling horizontally. A click outside of a child opens the list. */
@Composable
internal fun ChildrenRow(
    onClick: () -> Unit,
    modifier: Modifier,
    content: LazyListScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = KlickrTheme.spacing.s),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            content = content,
        )

        Chevron()
    }
}

@ComponentPreviews
@Composable
private fun EventChildrenFieldsPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                EmptyChildrenField(
                    title = "No actions",
                    description = "Add at least one action to the event",
                    onClick = {},
                    modifier = Modifier,
                )
                ChildrenRow(onClick = {}, modifier = Modifier) {
                    items(
                        listOf(
                            EventChildUiItem(icon = R.drawable.ic_action_click, name = "Click on reward", isInError = false),
                            EventChildUiItem(icon = R.drawable.ic_action_pause, name = "Wait", isInError = true),
                        )
                    ) { item -> EventActionCard(item = item, onClick = {}) }
                }
            }
        }
    }
}