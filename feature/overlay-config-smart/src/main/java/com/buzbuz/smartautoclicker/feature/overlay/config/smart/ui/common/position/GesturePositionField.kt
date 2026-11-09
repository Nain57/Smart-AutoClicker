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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.position

import android.graphics.Bitmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.CardStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.PREVIEW_DEVICE_PHONE_LARGE_LANDSCAPE
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.ScreenConditionThumbnail
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.previewImageCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.item.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position.GesturePositionUiState

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The position of a click or of a gesture motion: either a pair of coordinates, each one being a number or a counter,
 * or a screen condition of the parent event.
 *
 * @param isConditionSelectionVisible false to only allow coordinates, when the parent event has no screen conditions.
 * @param bitmapProvider loads the bitmap of an image condition, null if it can't be loaded.
 * @param onConditionButtonClicked called to pick a condition, or to remove it if the position is already on one.
 * @param onConditionClicked called to pick another condition, only when it is selectable.
 */
@Composable
internal fun GesturePositionField(
    position: GesturePositionUiState,
    isConditionSelectionVisible: Boolean,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onXChanged: (String) -> Unit,
    onYChanged: (String) -> Unit,
    onXCounterClicked: () -> Unit,
    onYCounterClicked: () -> Unit,
    onSelectPositionClicked: () -> Unit,
    onConditionButtonClicked: () -> Unit,
    onConditionClicked: () -> Unit,
    modifier: Modifier = Modifier,
    selectPositionButtonModifier: Modifier = Modifier,
    conditionButtonModifier: Modifier = Modifier,
) {
    val isOnCondition = position is GesturePositionUiState.OnCondition

    if (LocalDialogSizeClass.current.isTwoPanes) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            PositionInput(
                position = position,
                bitmapProvider = bitmapProvider,
                onXChanged = onXChanged,
                onYChanged = onYChanged,
                onXCounterClicked = onXCounterClicked,
                onYCounterClicked = onYCounterClicked,
                onConditionClicked = onConditionClicked,
                modifier = Modifier.weight(1f),
            )

            // Each button is aligned on the text box of a coordinate field, below its label space. The weights keep
            // both buttons at the same height when only one of them wraps its text.
            Column(
                modifier = Modifier
                    .widthIn(fraction = 0.5f, max = PositionButtonMaxWidth)
                    .height(IntrinsicSize.Min),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                SelectPositionButton(
                    onClick = onSelectPositionClicked,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = KlickrTheme.spacing.s)
                        .then(selectPositionButtonModifier)
                        .fillMaxWidth()
                        .heightIn(min = OutlinedTextFieldDefaults.MinHeight),
                )

                if (isConditionSelectionVisible) {
                    ConditionButton(
                        isOnCondition = isOnCondition,
                        onClick = onConditionButtonClicked,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = KlickrTheme.spacing.s)
                            .then(conditionButtonModifier)
                            .fillMaxWidth()
                            .heightIn(min = OutlinedTextFieldDefaults.MinHeight),
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            PositionInput(
                position = position,
                bitmapProvider = bitmapProvider,
                onXChanged = onXChanged,
                onYChanged = onYChanged,
                onXCounterClicked = onXCounterClicked,
                onYCounterClicked = onYCounterClicked,
                onConditionClicked = onConditionClicked,
            )

            // Both buttons keep the same height when only one of them wraps its text.
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
            ) {
                SelectPositionButton(
                    onClick = onSelectPositionClicked,
                    modifier = selectPositionButtonModifier
                        .weight(1f, fill = false)
                        .widthIn(max = PositionButtonMaxWidth)
                        .fillMaxSize(),
                )

                if (isConditionSelectionVisible) {
                    ConditionButton(
                        isOnCondition = isOnCondition,
                        onClick = onConditionButtonClicked,
                        modifier = conditionButtonModifier
                            .weight(1f, fill = false)
                            .widthIn(max = PositionButtonMaxWidth)
                            .fillMaxSize(),
                    )
                }
            }
        }
    }
}

/** Takes [fraction] of the available width, up to [max]. The remaining width is left to the next siblings. */
private fun Modifier.widthIn(fraction: Float, max: Dp): Modifier = layout { measurable, constraints ->
    val width = min((constraints.maxWidth * fraction).roundToInt(), max.roundToPx())
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

private val PositionButtonMaxWidth = 200.dp

/** The coordinates fields, or the condition card over faded coordinates if the position is on a condition. */
@Composable
private fun PositionInput(
    position: GesturePositionUiState,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onXChanged: (String) -> Unit,
    onYChanged: (String) -> Unit,
    onXCounterClicked: () -> Unit,
    onYCounterClicked: () -> Unit,
    onConditionClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (position) {
        is GesturePositionUiState.Coordinates -> CoordinateFields(
            x = position.x,
            y = position.y,
            onXChanged = onXChanged,
            onYChanged = onYChanged,
            onXCounterClicked = onXCounterClicked,
            onYCounterClicked = onYCounterClicked,
            modifier = modifier,
        )

        is GesturePositionUiState.OnCondition -> Box(modifier = modifier) {
            // Inert empty coordinates, faded behind the condition card.
            CoordinateFields(
                x = "",
                y = "",
                onXChanged = {},
                onYChanged = {},
                onXCounterClicked = {},
                onYCounterClicked = {},
                modifier = Modifier.clearAndSetSemantics {},
            )
            CoordinatesFade(
                color = KlickrTheme.colors.fadeBackground,
                overflow = KlickrTheme.spacing.m,
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {},
            )
            PositionConditionCard(
                position = position,
                bitmapProvider = bitmapProvider,
                onClick = onConditionClicked,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = KlickrTheme.spacing.xl, vertical = KlickrTheme.spacing.l),
            )
        }
    }
}

@Composable
private fun SelectPositionButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconTextButton(
        icon = R.drawable.ic_position,
        text = stringResource(R.string.button_title_position),
        onClick = onClick,
        modifier = modifier,
        style = IconTextButtonStyle.FilledTonal,
        maxLines = 2,
    )
}

@Composable
private fun ConditionButton(isOnCondition: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconTextButton(
        icon = if (isOnCondition) R.drawable.ds_ic_cancel else R.drawable.ic_screen_event,
        text = stringResource(
            if (isOnCondition) R.string.button_title_condition_remove
            else R.string.button_title_condition_pick
        ),
        onClick = onClick,
        modifier = modifier,
        style = IconTextButtonStyle.FilledTonal,
        maxLines = 2,
    )
}

@Composable
private fun CoordinateFields(
    x: String,
    y: String,
    onXChanged: (String) -> Unit,
    onYChanged: (String) -> Unit,
    onXCounterClicked: () -> Unit,
    onYCounterClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
    ) {
        CoordinateField(
            value = x,
            label = stringResource(R.string.field_title_position_x),
            onValueChanged = onXChanged,
            onCounterClicked = onXCounterClicked,
        )
        CoordinateField(
            value = y,
            label = stringResource(R.string.field_title_position_y),
            onValueChanged = onYChanged,
            onCounterClicked = onYCounterClicked,
        )
    }
}

/**
 * Fades the coordinates behind the condition card. The gradient edges are drawn in the empty space around the
 * fields, by [overflow] on each side, so the fields are fully under the solid fade.
 */
@Composable
private fun CoordinatesFade(color: Color, overflow: Dp, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawBehind {
            val overflowPx = overflow.toPx()
            val bounds = Rect(
                offset = Offset(-overflowPx, -overflowPx),
                size = Size(size.width + 2 * overflowPx, size.height + 2 * overflowPx),
            )
            val verticalEdgeRatio = overflowPx / bounds.height
            val horizontalEdgeRatio = overflowPx / bounds.width

            // The horizontal gradient masks the vertical one, in a layer to keep the content below untouched.
            drawIntoCanvas { it.saveLayer(bounds, Paint()) }
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    verticalEdgeRatio to color,
                    1f - verticalEdgeRatio to color,
                    1f to Color.Transparent,
                    startY = bounds.top,
                    endY = bounds.bottom,
                ),
                topLeft = bounds.topLeft,
                size = bounds.size,
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    horizontalEdgeRatio to Color.Black,
                    1f - horizontalEdgeRatio to Color.Black,
                    1f to Color.Transparent,
                    startX = bounds.left,
                    endX = bounds.right,
                ),
                topLeft = bounds.topLeft,
                size = bounds.size,
                blendMode = BlendMode.DstIn,
            )
            drawIntoCanvas { it.restore() }
        },
    )
}

/** The condition clicked on, selecting another one when clicked if the user must pick it. */
@Composable
private fun PositionConditionCard(
    position: GesturePositionUiState.OnCondition,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(
        when {
            position.inError -> R.string.message_title_gesture_on_condition_error
            position.condition != null -> R.string.message_title_gesture_on_condition_and
            else -> R.string.message_title_gesture_on_condition_or
        }
    )
    val description = FieldDescription.Single(
        when {
            position.inError -> stringResource(R.string.message_desc_gesture_on_condition_error)
            position.condition != null ->
                stringResource(R.string.message_desc_gesture_on_condition_and, position.condition.name)
            else -> stringResource(R.string.message_desc_gesture_on_condition_or)
        }
    )
    ContentCard(
        modifier = modifier.fillMaxWidth(),
        style = CardStyle.Outlined,
        onClick = if (position.isConditionSelectable) onClick else null,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val condition = position.condition
            val iconModifier = Modifier.size(ConditionThumbnailSize)
            when {
                position.inError -> Icon(
                    painter = painterResource(R.drawable.ds_ic_cancel),
                    contentDescription = null,
                    modifier = iconModifier,
                    tint = MaterialTheme.colorScheme.error,
                )
                condition != null -> ScreenConditionThumbnail(
                    visualization = condition.visualization,
                    bitmapProvider = bitmapProvider,
                    modifier = iconModifier,
                )
                else -> Icon(
                    painter = painterResource(R.drawable.ic_screen_event),
                    contentDescription = null,
                    modifier = iconModifier,
                )
            }

            TitleAndDescription(
                title = title,
                description = description,
                isError = position.inError,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val ConditionThumbnailSize = 64.dp

@ComponentPreviews
@Preview(device = PREVIEW_DEVICE_PHONE_LARGE_LANDSCAPE)
@Composable
private fun GesturePositionFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        ProvideDialogSizeClass {
            Surface {
                Column(
                    modifier = Modifier.padding(KlickrTheme.spacing.l),
                    verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                ) {
                    GesturePositionFieldPreviewList()

                    HorizontalDivider(thickness = KlickrTheme.spacing.xs)

                    CompositionLocalProvider(
                        LocalDialogSizeClass provides WindowSizeClass(
                            minWidthDp = WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
                            minHeightDp = 0,
                        ),
                    ) {
                        GesturePositionFieldPreviewList()
                    }
                }
            }
        }
    }
}

@Composable
private fun GesturePositionFieldPreviewList() {
    listOf(
        GesturePositionUiState.Coordinates(x = "540", y = "{offset}"),
        GesturePositionUiState.OnCondition(
            condition = previewScreenConditionItem(
                name = "Play button",
                visualization = ScreenConditionVisualization.Image(previewImageCondition()),
                isInError = false,
            ),
            isConditionSelectable = true,
            inError = false,
        ),
        GesturePositionUiState.OnCondition(condition = null, isConditionSelectable = false, inError = false),
        GesturePositionUiState.OnCondition(condition = null, isConditionSelectable = true, inError = true),
    ).forEachIndexed { index, position ->
        if (index != 0) HorizontalDivider()
        GesturePositionField(
            position = position,
            isConditionSelectionVisible = true,
            bitmapProvider = { null },
            onXChanged = {},
            onYChanged = {},
            onXCounterClicked = {},
            onYCounterClicked = {},
            onSelectPositionClicked = {},
            onConditionButtonClicked = {},
            onConditionClicked = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
