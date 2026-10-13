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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SliderField
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Base layout of the dialogs: a [DialogTopBar], the [content] and an optional [bottomBar].
 * The [floatingActionButton] is drawn over the bottom end of the content, usually a [FabColumn].
 *
 * The content takes at most the height left by the bars, but the dialog wraps it when it is smaller.
 * It is not scrollable: the content is responsible for it, as a list may need a lazy layout. When there is a
 * floating action button, the content should also add some bottom padding to keep its last item reachable.
 */
@Composable
fun DialogScaffold(
    title: String,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        DialogTopBar(title = title, onDismissClick = onDismissClick, actions = actions)

        Box(modifier = Modifier.weight(1f, fill = false)) {
            content()

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(KlickrTheme.spacing.l),
            ) {
                floatingActionButton()
            }
        }

        bottomBar()
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DialogScaffoldPreview() {
    KlickrTheme(dynamicColor = false) {
        DialogScaffold(
            title = "Dialog title",
            onDismissClick = {},
            actions = {
                ActionIconButton(
                    icon = R.drawable.ds_ic_add,
                    contentDescription = null,
                    onClick = {},
                    style = IconButtonStyle.Filled,
                )
            },
            floatingActionButton = {
                FabColumn {
                    PrimaryFab(icon = R.drawable.ds_ic_add, contentDescription = "Add", onClick = {})
                }
            },
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(KlickrTheme.spacing.l),
            ) {
                ContentCard(modifier = Modifier.fillMaxWidth(), title = "Card title") {
                    SliderField(title = "First field", value = 4f, onValueChange = {}, valueRange = 0f..20f)
                    HorizontalFieldDivider()
                    Text("Second field")
                }
            }
        }
    }
}
