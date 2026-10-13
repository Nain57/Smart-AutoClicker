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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.appbar

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Top app bar of the activity screens: `[navigate up] title [actions]`.
 *
 * To reproduce the View screens, pass `TopAppBarDefaults.enterAlwaysScrollBehavior()` as [scrollBehavior] for the
 * screens with a scrolling list (scroll|enterAlways|snap), and connect its nestedScrollConnection to the screen
 * Scaffold. The bar then takes its scrolled container color when the content is scrolled, as with liftOnScroll.
 *
 * @param onNavigateUp null to hide the navigation icon, on the root screens.
 * @param actions usually some [ActionIconButton] with the standard style.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onNavigateUp: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        navigationIcon = {
            if (onNavigateUp != null) {
                ActionIconButton(
                    icon = R.drawable.ds_ic_back,
                    contentDescription = stringResource(R.string.ds_content_desc_navigate_up),
                    onClick = onNavigateUp,
                )
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
    )
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBarPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(vertical = KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                AppTopBar(title = "Root screen") {
                    ActionIconButton(icon = R.drawable.ds_ic_add, contentDescription = "Add", onClick = {})
                    ActionIconButton(icon = R.drawable.ds_ic_finger, contentDescription = "Settings", onClick = {})
                }
                AppTopBar(title = "Child screen with a very long title that doesn't fit", onNavigateUp = {})
            }
        }
    }
}
