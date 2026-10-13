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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.lists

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.Chevron
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Item of a list of choices, opening the selected one: `[icon] title/description >`.
 * The item is taller when it has an icon or a description.
 */
@Composable
fun ChoiceListItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val minHeight =
        if (icon != null || description != null) KlickrTheme.dimensions.itemHeightBig
        else KlickrTheme.dimensions.itemHeight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = minHeight)
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.s)
            .alpha(if (enabled) ALPHA_ENABLED else ALPHA_DISABLED),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.size(KlickrTheme.dimensions.dialogChoiceIconSize),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xxs),
        ) {
            Text(text = title, style = KlickrTheme.typography.listItemTitle)
            if (description != null) {
                Text(
                    text = description,
                    style = KlickrTheme.typography.listItemDescription,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Chevron()
    }
}

private const val ALPHA_ENABLED = 1f
private const val ALPHA_DISABLED = 0.5f

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ChoiceListItemPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column {
                ChoiceListItem(
                    title = "Choice with icon",
                    description = "A description long enough to wrap on a second line, and be ellipsized after it.",
                    onClick = {},
                    icon = { Icon(painterResource(R.drawable.ds_ic_finger), contentDescription = null) },
                )
                ChoiceListItem(title = "Choice with description", description = "Description", onClick = {})
                ChoiceListItem(title = "Small choice", onClick = {})
                ChoiceListItem(title = "Disabled choice", onClick = {}, enabled = false)
            }
        }
    }
}
