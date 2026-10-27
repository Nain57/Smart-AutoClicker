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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SliderField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * Base layout of the dialogs: a [DialogTopBar], the [content] and an optional [bottomBar].
 * The [floatingActionButton] is drawn over the bottom end of the content, usually a [FabColumn].
 *
 * The content takes at most the height left by the bars, but the dialog wraps it when it is smaller, down to
 * [minHeight]. It is not scrollable: the content is responsible for it, as a list may need a lazy layout. When there is
 * a floating action button, the content should also add some bottom padding to keep its last item reachable.
 *
 * @param minHeight the minimum height of the whole dialog, the content is enlarged to reach it: it receives it as its
 * minimum height constraint, allowing it to center itself, as an EmptyListContent does.
 * @param dismissButtonModifier the modifier of the top bar dismiss button, to monitor it for the tutorials.
 */
@Composable
fun DialogScaffold(
    title: String,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 0.dp,
    dismissIcon: DialogDismissIcon = DialogDismissIcon.Close,
    dismissButtonModifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    DialogScaffold(
        topBar = {
            DialogTopBar(
                title = title,
                onDismissClick = onDismissClick,
                dismissIcon = dismissIcon,
                dismissButtonModifier = dismissButtonModifier,
                actions = actions,
            )
        },
        modifier = modifier,
        minHeight = minHeight,
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
        content = content,
    )
}

/**
 * Base layout of the dialogs with a custom [topBar], such as a [SearchDialogTopBar].
 * See the other DialogScaffold for the layout of the [content], [bottomBar] and [floatingActionButton].
 */
@Composable
fun DialogScaffold(
    topBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 0.dp,
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val backgroundColor = MaterialTheme.colorScheme.surfaceContainerLowest

    CompositionLocalProvider(LocalContentColor provides contentColorFor(backgroundColor)) {
        DialogScaffoldLayout(
            topBar = topBar,
            modifier = modifier.background(backgroundColor),
            minHeight = minHeight,
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            content = content,
        )
    }
}

@Composable
private fun DialogScaffoldLayout(
    topBar: @Composable () -> Unit,
    modifier: Modifier,
    minHeight: Dp,
    bottomBar: @Composable () -> Unit,
    floatingActionButton: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(
            topBar,
            { Box(propagateMinConstraints = true) { content() } },
            { Box(modifier = Modifier.padding(KlickrTheme.spacing.l)) { floatingActionButton() } },
            bottomBar,
        ),
        modifier = modifier.fillMaxWidth(),
    ) { (topBarMeasurables, contentMeasurables, fabMeasurables, bottomBarMeasurables), constraints ->
        val maxHeight = if (constraints.hasBoundedHeight) constraints.maxHeight else Constraints.Infinity
        val barsConstraints = constraints.copy(minHeight = 0)

        val topBars = topBarMeasurables.map { it.measure(barsConstraints) }
        val bottomBars = bottomBarMeasurables.map { it.measure(barsConstraints) }
        val barsHeight = topBars.sumOf { it.height } + bottomBars.sumOf { it.height }

        val contentMaxHeight =
            if (maxHeight == Constraints.Infinity) Constraints.Infinity
            else (maxHeight - barsHeight).coerceAtLeast(0)
        val contentMinHeight = (minHeight.roundToPx() - barsHeight).coerceIn(0, contentMaxHeight)
        val contents = contentMeasurables.map {
            it.measure(constraints.copy(minHeight = contentMinHeight, maxHeight = contentMaxHeight))
        }

        val contentHeight = contents.maxOfOrNull { it.height } ?: contentMinHeight
        val fabs = fabMeasurables.map {
            it.measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = contentHeight))
        }

        val topBarsHeight = topBars.sumOf { it.height }
        layout(constraints.maxWidth, barsHeight + contentHeight) {
            var y = 0
            listOf(topBars, contents, bottomBars).forEach { placeables ->
                placeables.forEach { it.placeRelative(0, y) }
                y += placeables.maxOfOrNull { it.height } ?: 0
            }

            // Over the bottom end of the content
            fabs.forEach { fab ->
                fab.placeRelative(
                    x = constraints.maxWidth - fab.width,
                    y = topBarsHeight + contentHeight - fab.height,
                )
            }
        }
    }
}

@ScreenPreviews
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
