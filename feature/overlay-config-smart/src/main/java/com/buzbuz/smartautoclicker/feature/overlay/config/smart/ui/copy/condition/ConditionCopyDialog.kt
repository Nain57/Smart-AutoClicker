/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.condition

import android.graphics.Bitmap
import android.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.SearchDialogTopBar
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.ListHeader
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.ScreenConditionCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.ScreenConditionCardSize
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.previewImageCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.common.CopyListItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition.FixConditionsCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Selects conditions to copy into the edited event. The copies are added to the event before closing the dialog. The
 * event edition must be started before pushing it.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param insertionIndex the index of the first copy in the event conditions, null to add them at the end.
 * @param onConditionsCopied called with the copied conditions, once they are added to the event and the dialog is
 * closed.
 */
internal class ConditionCopyDestination(
    val insertionIndex: Int? = null,
    val onConditionsCopied: (List<Condition>) -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.CONDITION_COPY
}

@Composable
internal fun ConditionCopyScreen(
    backStack: OverlayBackStack,
    destination: ConditionCopyDestination,
    viewModel: ConditionCopyViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    ConditionCopyDialog(
        uiState = uiState,
        bitmapProvider = viewModel::getConditionBitmap,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onDismissClicked = dropUnlessResumed(block = close),
        onConditionClicked = viewModel::toggleCheckedForCopy,
        onCopyClicked = dropUnlessResumed {
            val saveAndClose: (List<Condition>) -> Unit = { conditions ->
                viewModel.saveCopyConditions(conditions, destination.insertionIndex)
                close()
                destination.onConditionsCopied(conditions)
            }

            val copyConditions = viewModel.getConditionsCopy()
            if (viewModel.conditionsCopyShouldWarnUser(copyConditions)) {
                backStack.push(
                    FixConditionsCopyDestination(conditionsToCopy = copyConditions, onFixConfirmed = saveAndClose),
                    displayOverCurrent = true,
                )
                return@dropUnlessResumed
            }

            saveAndClose(copyConditions)
        },
    )
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param bitmapProvider loads the bitmap of an image condition, null if it can't be loaded.
 */
@Composable
internal fun ConditionCopyDialog(
    uiState: ConditionCopyUiState?,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onSearchQueryChange: (String) -> Unit,
    onDismissClicked: () -> Unit,
    onConditionClicked: (id: Identifier) -> Unit,
    onCopyClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        topBar = {
            SearchDialogTopBar(
                title = stringResource(R.string.dialog_overlay_title_copy_from),
                searchHint = stringResource(R.string.search_view_hint_condition_copy),
                onSearchQueryChange = onSearchQueryChange,
                onDismissClick = onDismissClicked,
            ) {
                ActionIconButton(
                    icon = R.drawable.ds_ic_copy,
                    contentDescription = stringResource(R.string.content_desc_copy_button),
                    onClick = onCopyClicked,
                    style = IconButtonStyle.Filled,
                    enabled = uiState?.canBeCopied == true,
                )
            }
        },
        modifier = modifier,
        minHeight = KlickrTheme.dimensions.dialogNavigationMinHeight,
    ) {
        when {
            uiState == null -> Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.items.isEmpty() -> EmptyListContent(title = stringResource(R.string.message_empty_copy))

            else -> Box(propagateMinConstraints = true) {
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    // Not GridCells.FixedSize: the headers and trigger items must span the whole width.
                    columns = GridCells.Adaptive(ScreenConditionCardSize + KlickrTheme.spacing.m * 2),
                    state = gridState,
                    contentPadding = PaddingValues(vertical = KlickrTheme.spacing.s),
                ) {
                    itemsIndexed(
                        items = uiState.items,
                        key = { _, item -> item.listKey },
                        span = { _, item ->
                            if (item is ConditionCopyItem.ConditionItem.Screen) GridItemSpan(1)
                            else GridItemSpan(maxLineSpan)
                        },
                    ) { index, item ->
                        when (item) {
                            is ConditionCopyItem.HeaderItem ->
                                ListHeader(title = stringResource(item.title), modifier = Modifier.animateItem())

                            is ConditionCopyItem.ConditionItem.Screen -> ScreenConditionCopyCard(
                                item = item,
                                bitmapProvider = bitmapProvider,
                                onClick = { onConditionClicked(item.id) },
                                modifier = Modifier.animateItem(),
                            )

                            is ConditionCopyItem.ConditionItem.Trigger -> Column(modifier = Modifier.animateItem()) {
                                if (uiState.items.getOrNull(index - 1) is ConditionCopyItem.ConditionItem) HorizontalDivider()
                                CopyListItem(
                                    icon = item.uiCondition.icon,
                                    name = item.uiCondition.name,
                                    description = item.uiCondition.description,
                                    isInError = item.uiCondition.isInError,
                                    checked = item.checked,
                                    onClick = { onConditionClicked(item.id) },
                                )
                            }
                        }
                    }
                }

                FastScroller(state = rememberFastScrollerState(gridState), modifier = Modifier.matchParentSize())
            }
        }
    }
}

/** A screen condition available for copy, with a checkbox telling if it is checked for copy. */
@Composable
private fun ScreenConditionCopyCard(
    item: ConditionCopyItem.ConditionItem.Screen,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = KlickrTheme.spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(ScreenConditionCardSize)) {
            ScreenConditionCard(
                item = item.uiCondition,
                bitmapProvider = bitmapProvider,
                onClick = onClick,
                modifier = Modifier.fillMaxSize(),
            )

            // The card handles the click: without onCheckedChange, the checkbox doesn't reserve a minimum touch target
            // size.
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(KlickrTheme.spacing.xs),
                shape = MaterialTheme.shapes.small,
            ) {
                Checkbox(checked = item.checked, onCheckedChange = null)
            }
        }
    }
}

private val ConditionCopyItem.listKey: String
    get() = when (this) {
        is ConditionCopyItem.HeaderItem -> "header/$title"
        is ConditionCopyItem.ConditionItem -> "condition/${id.listKey}"
    }

@ScreenPreviews
@Composable
private fun ConditionCopyDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ConditionCopyDialog(
            uiState = ConditionCopyUiState(
                items = listOf(
                    ConditionCopyItem.HeaderItem(R.string.list_header_copy_conditions_this),
                    ConditionCopyItem.ConditionItem.Screen(
                        uiCondition = previewScreenConditionItem(
                            name = "Reward button",
                            visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                            detectionTypeIcon = R.drawable.ic_detect_exact,
                            isInError = false,
                        ),
                        checked = true,
                    ),
                    ConditionCopyItem.ConditionItem.Screen(
                        uiCondition = previewScreenConditionItem(
                            name = "Red pixel",
                            visualization = ScreenConditionVisualization.Color(Color.RED),
                            isInError = false,
                        ),
                        checked = false,
                    ),
                    ConditionCopyItem.HeaderItem(R.string.list_header_copy_conditions_all),
                    ConditionCopyItem.ConditionItem.Screen(
                        uiCondition = previewScreenConditionItem(
                            name = "Victory text",
                            visualization = ScreenConditionVisualization.Text("Victory"),
                            isInError = true,
                        ),
                        checked = false,
                    ),
                ),
                canBeCopied = true,
            ),
            bitmapProvider = { null },
            onSearchQueryChange = {},
            onDismissClicked = {},
            onConditionClicked = {},
            onCopyClicked = {},
        )
    }
}
