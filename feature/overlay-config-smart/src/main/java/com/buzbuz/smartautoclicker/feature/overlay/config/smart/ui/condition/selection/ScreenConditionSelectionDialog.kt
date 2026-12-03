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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection

import android.graphics.Bitmap
import android.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.EmptyListContent
import com.buzbuz.smartautoclicker.core.common.designsystem.components.lists.SpaceBetweenArrangement
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.FastScroller
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll.rememberFastScrollerState
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.FirstDetectedConditionCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.ScreenConditionCard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.ScreenConditionCardSize
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.previewImageCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * Selects a screen condition among [conditions]. Push it over the current dialog, as the user goes back to it right
 * after the selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param onConditionSelected called with the selected condition, before closing the dialog.
 * @param onFirstDetectedSelected called when the "first detected condition" choice is selected, before closing the
 * dialog. Null to not offer this choice.
 */
internal class ScreenConditionSelectionDestination(
    val conditions: List<ScreenCondition>,
    val onConditionSelected: (ScreenCondition) -> Unit,
    val onFirstDetectedSelected: (() -> Unit)? = null,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.SCREEN_CONDITION_SELECTION
}

@Composable
internal fun ScreenConditionSelectionScreen(
    backStack: OverlayBackStack,
    destination: ScreenConditionSelectionDestination,
    viewModel: ScreenConditionSelectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }

    BackHandler(onBack = close)

    ScreenConditionSelectionDialog(
        uiState = uiState,
        bitmapProvider = viewModel::getConditionBitmap,
        onDismissClicked = dropUnlessResumed(block = close),
        onConditionClicked = { id ->
            viewModel.getCondition(id)?.let(destination.onConditionSelected)
            close()
        },
        onFirstDetectedClicked = {
            destination.onFirstDetectedSelected?.invoke()
            close()
        },
    )
}

/** @param bitmapProvider loads the bitmap of an image condition, null if it can't be loaded. */
@Composable
internal fun ScreenConditionSelectionDialog(
    uiState: ScreenConditionSelectionUiState,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onDismissClicked: () -> Unit,
    onConditionClicked: (Identifier) -> Unit,
    onFirstDetectedClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_condition_selection),
        onDismissClick = onDismissClicked,
        modifier = modifier,
    ) {
        if (uiState.conditions.isEmpty()) {
            EmptyListContent(title = stringResource(R.string.message_empty_screen_condition_list_title))
        } else {
            Box(propagateMinConstraints = true) {
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    columns = GridCells.FixedSize(ScreenConditionCardSize),
                    state = gridState,
                    contentPadding = PaddingValues(KlickrTheme.spacing.l),
                    horizontalArrangement = SpaceBetweenArrangement(minSpacing = KlickrTheme.spacing.m),
                    verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
                ) {
                    if (uiState.isFirstDetectedSelectable) {
                        item(key = FIRST_DETECTED_ITEM_KEY) {
                            FirstDetectedConditionCard(
                                onClick = dropUnlessResumed(block = onFirstDetectedClicked),
                                modifier = Modifier.animateItem().size(ScreenConditionCardSize),
                            )
                        }
                    }

                    itemsIndexed(uiState.conditions, key = { _, item -> item.id.listKey }) { index, item ->
                        ScreenConditionCard(
                            item = item,
                            bitmapProvider = bitmapProvider,
                            onClick = dropUnlessResumed { onConditionClicked(item.id) },
                            modifier = Modifier
                                .animateItem()
                                .size(ScreenConditionCardSize)
                                .then(
                                    if (index == 0) Modifier.tutorialMonitored(
                                        MonitoredViewType.CONDITION_SELECTOR_DIALOG_ITEM_FIRST
                                    )
                                    else Modifier
                                ),
                        )
                    }
                }

                FastScroller(state = rememberFastScrollerState(gridState), modifier = Modifier.matchParentSize())
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun ScreenConditionSelectionDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ScreenConditionSelectionDialog(
            uiState = ScreenConditionSelectionUiState(
                conditions = listOf(
                    previewScreenConditionItem(
                        name = "Reward button",
                        visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                        detectionTypeIcon = R.drawable.ic_detect_exact,
                        isInError = false,
                    ),
                    previewScreenConditionItem(
                        name = "Red pixel",
                        visualization = ScreenConditionVisualization.Color(Color.RED),
                        isInError = false,
                    ),
                    previewScreenConditionItem(
                        name = "Victory text",
                        visualization = ScreenConditionVisualization.Text("Victory"),
                        isInError = true,
                    ),
                ),
                isFirstDetectedSelectable = true,
            ),
            bitmapProvider = { null },
            onDismissClicked = {},
            onConditionClicked = {},
            onFirstDetectedClicked = {},
        )
    }
}

private const val FIRST_DETECTED_ITEM_KEY = "first_detected"
