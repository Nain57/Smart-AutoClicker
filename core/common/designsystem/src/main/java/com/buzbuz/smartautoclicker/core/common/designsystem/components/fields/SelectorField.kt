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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.fields

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


@Composable
fun SelectorField(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: FieldDescription? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    FieldRow(
        modifier = modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        enabled = enabled,
        leading = icon,
        trailing = { Chevron() },
    ) {
        TitleAndDescription(title = title, description = description, isError = isError)
    }
}

/** Indicates that clicking on the element navigates to another screen. */
@Composable
fun Chevron() {
    Icon(
        painter = painterResource(R.drawable.ds_ic_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SelectorFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(modifier = Modifier.padding(KlickrTheme.spacing.l)) {
                SelectorField(
                    title = "Selector field",
                    onClick = {},
                    description = FieldDescription.Single("Selected value"),
                )
                HorizontalFieldDivider()
                SelectorField(
                    title = "Selector field with icon",
                    onClick = {},
                    description = FieldDescription.Single("Selected value"),
                    icon = { Icon(painterResource(R.drawable.ds_ic_chevron_right), contentDescription = null) },
                )
                HorizontalFieldDivider()
                SelectorField(
                    title = "Selector field in error",
                    onClick = {},
                    description = FieldDescription.Single("Nothing selected"),
                    isError = true,
                )
                HorizontalFieldDivider()
                SelectorField(
                    title = "Disabled selector field",
                    onClick = {},
                    enabled = false,
                )
            }
        }
    }
}
