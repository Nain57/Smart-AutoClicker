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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.gesture

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.digitsWithMaxLength

/** The user interactions with the motions of the selected finger, each one receiving the id of the motion. */
@Immutable
internal class DumbGestureMotionCallbacks(
    val onExpandToggled: (Identifier) -> Unit,
    val onMoveUpClicked: (Identifier) -> Unit,
    val onMoveDownClicked: (Identifier) -> Unit,
    val onDeleteClicked: (Identifier) -> Unit,
    val onDurationChanged: (Identifier, String) -> Unit,
    val onXChanged: (Identifier, String) -> Unit,
    val onYChanged: (Identifier, String) -> Unit,
    val onSelectPositionClicked: (Identifier) -> Unit,
)

/** A motion of a dumb gesture finger, displaying only its summary while collapsed. */
@Composable
internal fun DumbGestureMotionCard(
    motion: DumbGestureMotionUiState,
    callbacks: DumbGestureMotionCallbacks,
    modifier: Modifier = Modifier,
) {
    val isExpandable = motion !is DumbGestureMotionUiState.Release

    ContentCard(
        modifier = modifier.fillMaxWidth(),
        onClick =
            if (isExpandable && !motion.isExpanded) { { callbacks.onExpandToggled(motion.id) } }
            else null,
        border = BorderStroke(MotionBorderWidth, motion.color()),
    ) {
        DumbGestureMotionHeader(motion = motion, isExpandable = isExpandable, callbacks = callbacks)

        if (!motion.isExpanded) return@ContentCard

        HorizontalFieldDivider()
        Column(
            modifier = Modifier.padding(vertical = KlickrTheme.spacing.s),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            when (motion) {
                is DumbGestureMotionUiState.Press -> PositionFields(
                    motionId = motion.id,
                    positionX = motion.positionX,
                    positionY = motion.positionY,
                    callbacks = callbacks,
                )

                is DumbGestureMotionUiState.Move -> {
                    PositionFields(
                        motionId = motion.id,
                        positionX = motion.positionX,
                        positionY = motion.positionY,
                        callbacks = callbacks,
                    )
                    DurationField(
                        value = motion.durationMs,
                        isError = motion.isInError,
                        onValueChanged = { callbacks.onDurationChanged(motion.id, it) },
                    )
                }

                is DumbGestureMotionUiState.Wait -> DurationField(
                    value = motion.durationMs,
                    isError = motion.isInError,
                    onValueChanged = { callbacks.onDurationChanged(motion.id, it) },
                )

                is DumbGestureMotionUiState.Release -> Unit
            }
        }
    }
}

/** The title and the summary of the motion, with its reordering and deletion buttons while expanded. */
@Composable
private fun DumbGestureMotionHeader(
    motion: DumbGestureMotionUiState,
    isExpandable: Boolean,
    callbacks: DumbGestureMotionCallbacks,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TitleAndDescription(
            title = stringResource(motion.titleRes()),
            modifier = Modifier.weight(1f),
            description = if (motion.isExpanded) null else FieldDescription.Single(motion.description),
            isError = motion.isInError,
        )

        if (motion is DumbGestureMotionUiState.Intermediate && motion.isExpanded) {
            ActionIconButton(
                icon = R.drawable.ds_ic_move_up,
                contentDescription = null,
                onClick = { callbacks.onMoveUpClicked(motion.id) },
                style = IconButtonStyle.Outlined,
                enabled = motion.canMoveUp,
            )
            ActionIconButton(
                icon = R.drawable.ds_ic_move_down,
                contentDescription = null,
                onClick = { callbacks.onMoveDownClicked(motion.id) },
                style = IconButtonStyle.Outlined,
                enabled = motion.canMoveDown,
            )
            ActionIconButton(
                icon = R.drawable.ds_ic_delete,
                contentDescription = null,
                onClick = { callbacks.onDeleteClicked(motion.id) },
                style = IconButtonStyle.Outlined,
            )
        }

        if (isExpandable) {
            ActionIconButton(
                icon = if (motion.isExpanded) R.drawable.ds_ic_chevron_up else R.drawable.ds_ic_chevron_down,
                contentDescription = null,
                onClick = { callbacks.onExpandToggled(motion.id) },
            )
        }
    }
}

@Composable
private fun PositionFields(
    motionId: Identifier,
    positionX: String,
    positionY: String,
    callbacks: DumbGestureMotionCallbacks,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
        TextInputField(
            value = positionX,
            onValueChange = { callbacks.onXChanged(motionId, it) },
            label = stringResource(R.string.field_title_position_x),
            modifier = Modifier.weight(1f),
            inputTransformation = digitsWithMaxLength(POSITION_MAX_LENGTH),
        )
        TextInputField(
            value = positionY,
            onValueChange = { callbacks.onYChanged(motionId, it) },
            label = stringResource(R.string.field_title_position_y),
            modifier = Modifier.weight(1f),
            inputTransformation = digitsWithMaxLength(POSITION_MAX_LENGTH),
        )
    }

    IconTextButton(
        icon = R.drawable.ic_position,
        text = stringResource(R.string.button_title_position),
        onClick = { callbacks.onSelectPositionClicked(motionId) },
        modifier = Modifier.fillMaxWidth(),
        style = IconTextButtonStyle.FilledTonal,
    )
}

@Composable
private fun DurationField(
    value: String,
    isError: Boolean,
    onValueChanged: (String) -> Unit,
) {
    TextInputField(
        value = value,
        onValueChange = onValueChanged,
        label = stringResource(R.string.field_title_duration_ms),
        isError = isError,
        inputTransformation = digitsWithMaxLength(DURATION_MAX_LENGTH),
    )
}

private fun DumbGestureMotionUiState.titleRes(): Int =
    when (this) {
        is DumbGestureMotionUiState.Press -> R.string.item_title_gesture_press
        is DumbGestureMotionUiState.Move -> R.string.item_title_gesture_move
        is DumbGestureMotionUiState.Wait -> R.string.item_title_gesture_wait
        is DumbGestureMotionUiState.Release -> R.string.item_title_gesture_release
    }

@Composable
@ReadOnlyComposable
private fun DumbGestureMotionUiState.color(): Color =
    when (this) {
        is DumbGestureMotionUiState.Press -> KlickrTheme.colors.gesturePress
        is DumbGestureMotionUiState.Move -> KlickrTheme.colors.gestureMove
        is DumbGestureMotionUiState.Wait -> KlickrTheme.colors.gestureWait
        is DumbGestureMotionUiState.Release -> KlickrTheme.colors.gestureRelease
    }

internal val MotionBorderWidth = 2.dp

/** Enough digits for the maximum duration of a gesture. */
internal val DURATION_MAX_LENGTH: Int = DumbAction.DumbGesture.GESTURE_MAXIMUM_DURATION_MS.toString().length
/** Keeps the coordinates below [Int.MAX_VALUE]. */
private val POSITION_MAX_LENGTH = Int.MAX_VALUE.toString().length - 1

internal fun previewDumbGestureMotionCallbacks() = DumbGestureMotionCallbacks(
    onExpandToggled = {},
    onMoveUpClicked = {},
    onMoveDownClicked = {},
    onDeleteClicked = {},
    onDurationChanged = { _, _ -> },
    onXChanged = { _, _ -> },
    onYChanged = { _, _ -> },
    onSelectPositionClicked = {},
)

internal fun previewPressUiState(isExpanded: Boolean) = DumbGestureMotionUiState.Press(
    id = Identifier(id = 1L),
    isExpanded = isExpanded,
    description = "Press at [540, 1800]",
    positionX = "540",
    positionY = "1800",
)

internal fun previewMoveUiState(isExpanded: Boolean) = DumbGestureMotionUiState.Move(
    id = Identifier(id = 2L),
    isExpanded = isExpanded,
    description = "Move at [540, 600]",
    isInError = false,
    canMoveUp = false,
    canMoveDown = false,
    positionX = "540",
    positionY = "600",
    durationMs = "300",
)

internal fun previewReleaseUiState() = DumbGestureMotionUiState.Release(
    id = Identifier(id = 3L),
    description = "Release the finger from the screen",
)

@ComponentPreviews
@Composable
private fun DumbGestureMotionCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                listOf(
                    previewPressUiState(isExpanded = true),
                    previewMoveUiState(isExpanded = true).copy(canMoveDown = true),
                    DumbGestureMotionUiState.Wait(
                        id = Identifier(id = 4L),
                        isExpanded = false,
                        description = "Wait for 0 ms",
                        isInError = true,
                        canMoveUp = true,
                        canMoveDown = false,
                        durationMs = "0",
                    ),
                    previewReleaseUiState(),
                ).forEach { motion ->
                    DumbGestureMotionCard(motion = motion, callbacks = previewDumbGestureMotionCallbacks())
                }
            }
        }
    }
}
