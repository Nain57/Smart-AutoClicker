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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Top bar of the dialogs: `[dismiss] title [actions]`.
 * The [actions] are usually M3 icon buttons, filled for the main action and filled tonal for the secondary ones.
 *
 * @param dismissButtonModifier the modifier of the dismiss button, to monitor it for the tutorials.
 */
@Composable
fun DialogTopBar(
    title: String,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
    dismissButtonModifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    DialogTopBarSurface(modifier = modifier) {
        ActionIconButton(
            icon = R.drawable.ds_ic_clear,
            contentDescription = stringResource(R.string.ds_content_desc_close_dialog),
            onClick = onDismissClick,
            modifier = dismissButtonModifier,
        )

        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = KlickrTheme.typography.topBarTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        actions()
    }
}

/** The background and the row shared by the dialog top bars. */
@Composable
internal fun DialogTopBarSurface(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(KlickrTheme.dimensions.dialogTopBarHeight),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = KlickrTheme.dimensions.elevationLevel2,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = KlickrTheme.spacing.s),
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DialogTopBarPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(vertical = KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                DialogTopBar(title = "Without actions", onDismissClick = {})
                DialogTopBar(title = "With actions and a very long title that doesn't fit", onDismissClick = {}) {
                    ActionIconButton(
                        icon = R.drawable.ds_ic_clear,
                        contentDescription = null,
                        onClick = {},
                        style = IconButtonStyle.FilledTonal,
                    )
                    ActionIconButton(
                        icon = R.drawable.ds_ic_add,
                        contentDescription = null,
                        onClick = {},
                        style = IconButtonStyle.Filled,
                    )
                }
            }
        }
    }
}
