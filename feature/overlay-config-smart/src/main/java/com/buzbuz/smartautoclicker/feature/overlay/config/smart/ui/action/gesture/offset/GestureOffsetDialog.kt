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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.offset


import android.graphics.Bitmap

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.position.CoordinateField
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination

/**
 * Configures the offset in px applied to the position of a click or of a gesture motion. Push it over the current
 * dialog, as the user goes back to it right after the configuration. The scenario edition must be started before
 * pushing it, for the counter selection.
 *
 * The overlay windows are not restored after a process death, holding the callback in the destination is safe.
 *
 * @param currentOffset the offset when the dialog is opened.
 * @param condition the condition the offset is applied to, null if it isn't on one or if it can't be known.
 * @param onNewOffset called with the new offset when it is saved, before closing the dialog.
 */
internal class GestureOffsetDestination(
    val currentOffset: Position.Coordinates,
    val condition: ScreenCondition?,
    val onNewOffset: (Position.Coordinates) -> Unit,
) : DialogDestination

@Composable
internal fun GestureOffsetScreen(
    backStack: OverlayBackStack,
    destination: GestureOffsetDestination,
    viewModel: GestureOffsetViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: () -> Unit = { backStack.popUpTo(inclusive = true) { it === destination } }
    val pushCounterSelection: (onCounterSelected: (String) -> Unit) -> Unit = { onCounterSelected ->
        backStack.push(CounterSelectionDestination(onCounterSelected = onCounterSelected), displayOverCurrent = true)
    }

    BackHandler(onBack = close)

    GestureOffsetDialog(
        uiState = uiState,
        bitmapProvider = viewModel::getConditionBitmap,
        onSaveClicked = dropUnlessResumed {
            destination.onNewOffset(viewModel.getOffset())
            close()
        },
        onDismissClicked = dropUnlessResumed(block = close),
        onXChanged = viewModel::setX,
        onYChanged = viewModel::setY,
        onXCounterClicked = dropUnlessResumed { pushCounterSelection(viewModel::setXCounter) },
        onYCounterClicked = dropUnlessResumed { pushCounterSelection(viewModel::setYCounter) },
        onPreviewOffsetChanged = viewModel::setPreviewOffset,
    )
}

/** @param bitmapProvider loads the bitmap of the image condition the offset is applied to, null if it can't be. */
@Composable
internal fun GestureOffsetDialog(
    uiState: GestureOffsetUiState,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onSaveClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onXChanged: (String) -> Unit,
    onYChanged: (String) -> Unit,
    onXCounterClicked: () -> Unit,
    onYCounterClicked: () -> Unit,
    onPreviewOffsetChanged: (IntOffset) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.field_click_offset_title),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ds_ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
            )
        },
    ) {
        if (LocalDialogSizeClass.current.isTwoPanes) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OffsetFieldsCard(
                    uiState = uiState,
                    onXChanged = onXChanged,
                    onYChanged = onYChanged,
                    onXCounterClicked = onXCounterClicked,
                    onYCounterClicked = onYCounterClicked,
                    modifier = Modifier.width(OffsetFieldsCardWidthTwoPanes),
                )
                GestureOffsetVisualisation(
                    offset = uiState.previewOffset,
                    reference = uiState.reference,
                    bitmapProvider = bitmapProvider,
                    onOffsetChanged = onPreviewOffsetChanged,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                GestureOffsetVisualisation(
                    offset = uiState.previewOffset,
                    reference = uiState.reference,
                    bitmapProvider = bitmapProvider,
                    onOffsetChanged = onPreviewOffsetChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                OffsetFieldsCard(
                    uiState = uiState,
                    onXChanged = onXChanged,
                    onYChanged = onYChanged,
                    onXCounterClicked = onXCounterClicked,
                    onYCounterClicked = onYCounterClicked,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun OffsetFieldsCard(
    uiState: GestureOffsetUiState,
    onXChanged: (String) -> Unit,
    onYChanged: (String) -> Unit,
    onXCounterClicked: () -> Unit,
    onYCounterClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m)) {
            CoordinateField(
                value = uiState.x,
                label = stringResource(R.string.field_title_position_x),
                onValueChanged = onXChanged,
                onCounterClicked = onXCounterClicked,
                allowNegative = true,
            )
            CoordinateField(
                value = uiState.y,
                label = stringResource(R.string.field_title_position_y),
                onValueChanged = onYChanged,
                onCounterClicked = onYCounterClicked,
                allowNegative = true,
            )
        }
    }
}

/** Same width as the fields card of the View based landscape layout, the visualisation takes the rest. */
private val OffsetFieldsCardWidthTwoPanes = 200.dp

@ScreenPreviews
@Composable
private fun GestureOffsetDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            GestureOffsetDialog(
                uiState = GestureOffsetUiState(
                    x = "40",
                    y = "-25",
                    previewOffset = IntOffset(40, -25),
                    reference = GestureOffsetReference.Text(text = "Victory", maxSize = IntSize(600, 300)),
                ),
                bitmapProvider = { null },
                onSaveClicked = {},
                onDismissClicked = {},
                onXChanged = {},
                onYChanged = {},
                onXCounterClicked = {},
                onYCounterClicked = {},
                onPreviewOffsetChanged = {},
            )
        }
    }
}
