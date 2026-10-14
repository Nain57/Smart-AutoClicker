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
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.dimensions.Dimensions


/**
 * A page of a [NavigationDialogScaffold].
 *
 * @param hasError true to display an error badge on its navigation item, when a field of the page is invalid.
 */
@Immutable
data class NavigationDialogPage(
    @param:DrawableRes val icon: Int,
    val label: String,
    val hasError: Boolean = false,
)

/**
 * [DialogScaffold] displaying one page at a time, selected with a navigation bar at the bottom in portrait, or a
 * navigation rail at the start in landscape. The navigation is hidden when there is a single page.
 *
 * As the View based navigation dialogs, it is at least [Dimensions.dialogNavigationMinHeight] high, so the dialog
 * doesn't resize when switching pages.
 *
 * Each page keeps its saveable state (scroll position...) while another one is displayed. The ViewModels are not
 * scoped to a page: a page ViewModel is kept until the dialog is closed.
 *
 * In portrait, the navigation bar and the [floatingActionButton] are hidden while the keyboard is displayed, so they
 * don't obscure the focused field.
 *
 * @param pageModifier applied to the navigation item of each page, by index.
 * @param floatingActionButton the floating action button of the [selectedPage], usually a [FabColumn].
 * @param content the content of the [selectedPage].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NavigationDialogScaffold(
    title: String,
    onDismissClick: () -> Unit,
    pages: List<NavigationDialogPage>,
    selectedPage: Int,
    onPageSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    pageModifier: (Int) -> Modifier = { Modifier },
    floatingActionButton: @Composable (page: Int) -> Unit = {},
    content: @Composable (page: Int) -> Unit,
) {
    val isPortrait = LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE
    val isNavigationVisible = pages.size > 1
    val isBottomContentHidden = isPortrait && WindowInsets.isImeVisible

    val pagesStateHolder = rememberSaveableStateHolder()
    val pageContent: @Composable () -> Unit = {
        pagesStateHolder.SaveableStateProvider(selectedPage) {
            content(selectedPage)
        }
    }

    DialogScaffold(
        title = title,
        onDismissClick = onDismissClick,
        modifier = modifier,
        minHeight = KlickrTheme.dimensions.dialogNavigationMinHeight,
        actions = actions,
        bottomBar = {
            if (isPortrait && isNavigationVisible && !isBottomContentHidden) {
                DialogNavigationBar(pages, selectedPage, onPageSelected, pageModifier)
            }
        },
        floatingActionButton = {
            if (!isBottomContentHidden) floatingActionButton(selectedPage)
        },
    ) {
        if (!isPortrait && isNavigationVisible) {
            Row {
                DialogNavigationRail(pages, selectedPage, onPageSelected, pageModifier)
                // The rail fills the height of the Row, the page is enlarged to it as with DialogScaffold
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) {
                    pageContent()
                }
            }
        } else {
            pageContent()
        }
    }
}

@Composable
private fun DialogNavigationBar(
    pages: List<NavigationDialogPage>,
    selectedPage: Int,
    onPageSelected: (Int) -> Unit,
    pageModifier: (Int) -> Modifier,
) {
    // The dialog window is drawn over the system navigation bar
    NavigationBar(windowInsets = WindowInsets(0.dp)) {
        pages.forEachIndexed { index, page ->
            NavigationBarItem(
                selected = index == selectedPage,
                onClick = { onPageSelected(index) },
                icon = { PageIcon(page) },
                label = { Text(text = page.label) },
                modifier = pageModifier(index),
            )
        }
    }
}

@Composable
private fun DialogNavigationRail(
    pages: List<NavigationDialogPage>,
    selectedPage: Int,
    onPageSelected: (Int) -> Unit,
    pageModifier: (Int) -> Modifier,
) {
    NavigationRail(windowInsets = WindowInsets(0.dp)) {
        pages.forEachIndexed { index, page ->
            NavigationRailItem(
                selected = index == selectedPage,
                onClick = { onPageSelected(index) },
                icon = { PageIcon(page) },
                label = { Text(text = page.label) },
                modifier = pageModifier(index),
            )
        }
    }
}

@Composable
private fun PageIcon(page: NavigationDialogPage) {
    BadgedBox(
        badge = { if (page.hasError) ErrorBadge() },
    ) {
        Icon(painter = painterResource(page.icon), contentDescription = null)
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Landscape", widthDp = 720, heightDp = 360)
@Composable
private fun NavigationDialogScaffoldPreview() {
    var selectedPage by remember { mutableIntStateOf(0) }

    KlickrTheme(dynamicColor = false) {
        NavigationDialogScaffold(
            title = "Dialog title",
            onDismissClick = {},
            pages = listOf(
                NavigationDialogPage(icon = R.drawable.ds_ic_add, label = "First"),
                NavigationDialogPage(icon = R.drawable.ds_ic_finger, label = "Second", hasError = true),
                NavigationDialogPage(icon = R.drawable.ds_ic_back, label = "Third"),
            ),
            selectedPage = selectedPage,
            onPageSelected = { selectedPage = it },
            actions = {
                ActionIconButton(
                    icon = R.drawable.ds_ic_add,
                    contentDescription = null,
                    onClick = {},
                    style = IconButtonStyle.Filled,
                )
            },
            floatingActionButton = { page ->
                if (page == 0) {
                    FabColumn {
                        PrimaryFab(icon = R.drawable.ds_ic_add, contentDescription = "Add", onClick = {})
                    }
                }
            },
        ) { page ->
            Text(
                text = "Content of page $page",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .padding(KlickrTheme.spacing.l),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
