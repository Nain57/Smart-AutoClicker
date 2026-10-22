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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.gesture

import android.content.res.Configuration
import android.graphics.Bitmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.CardStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.TitleAndDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion.Release.Hold
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.position.GesturePositionField
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.position.GesturePositionUiState

/** The user interactions with the motions of the selected finger, each one receiving the id of the motion. */
@Immutable
internal class GestureMotionCallbacks(
    val onExpandToggled: (Identifier) -> Unit,
    val onMoveUpClicked: (Identifier) -> Unit,
    val onMoveDownClicked: (Identifier) -> Unit,
    val onDeleteClicked: (Identifier) -> Unit,
    val onDurationChanged: (Identifier, String) -> Unit,
    val onXChanged: (Identifier, String) -> Unit,
    val onYChanged: (Identifier, String) -> Unit,
    val onXCounterClicked: (Identifier) -> Unit,
    val onYCounterClicked: (Identifier) -> Unit,
    val onSelectPositionClicked: (Identifier) -> Unit,
    /** Called to pick a condition, or to remove it if the motion is already on one. */
    val onConditionButtonClicked: (Identifier, isOnCondition: Boolean) -> Unit,
    /** Called to pick another condition, only when it is selectable. */
    val onConditionClicked: (Identifier) -> Unit,
    val onOffsetClicked: (Identifier) -> Unit,
    val onReleaseWhenSelected: (Identifier, ReleaseWhenItem) -> Unit,
    val onHoldDurationChanged: (Identifier, String) -> Unit,
)

/** A motion of a gesture finger, displaying only its summary while collapsed. */
@Composable
internal fun GestureMotionCard(
    motion: GestureMotionUiState,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    callbacks: GestureMotionCallbacks,
    modifier: Modifier = Modifier,
) {
    val isExpandable = motion !is GestureMotionUiState.Release || motion.isExpandable

    ContentCard(
        modifier = modifier.fillMaxWidth(),
        onClick =
            if (isExpandable && !motion.isExpanded) { { callbacks.onExpandToggled(motion.id) } }
            else null,
    ) {
        GestureMotionHeader(motion = motion, isExpandable = isExpandable, callbacks = callbacks)

        if (!motion.isExpanded) return@ContentCard

        HorizontalFieldDivider()
        Column(
            modifier = Modifier.padding(vertical = KlickrTheme.spacing.s),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
        ) {
            when (motion) {
                is GestureMotionUiState.Press -> PositionFields(
                    motionId = motion.id,
                    position = motion.position,
                    isConditionSelectionVisible = motion.isConditionSelectionVisible,
                    offsetDescription = motion.offsetDescription,
                    bitmapProvider = bitmapProvider,
                    callbacks = callbacks,
                )

                is GestureMotionUiState.Move -> {
                    PositionFields(
                        motionId = motion.id,
                        position = motion.position,
                        isConditionSelectionVisible = motion.isConditionSelectionVisible,
                        offsetDescription = motion.offsetDescription,
                        bitmapProvider = bitmapProvider,
                        callbacks = callbacks,
                    )
                    DurationField(
                        value = motion.durationMs,
                        isError = motion.durationError,
                        onValueChanged = { callbacks.onDurationChanged(motion.id, it) },
                    )
                }

                is GestureMotionUiState.Wait -> DurationField(
                    value = motion.durationMs,
                    isError = motion.durationError,
                    onValueChanged = { callbacks.onDurationChanged(motion.id, it) },
                )

                is GestureMotionUiState.Release -> ReleaseFields(release = motion, callbacks = callbacks)
            }
        }
    }
}

/** The title and the summary of the motion, with its reordering and deletion buttons while expanded. */
@Composable
private fun GestureMotionHeader(
    motion: GestureMotionUiState,
    isExpandable: Boolean,
    callbacks: GestureMotionCallbacks,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TitleAndDescription(
            title = stringResource(motion.titleRes()),
            modifier = Modifier.weight(1f),
            description = if (motion.isExpanded) null else FieldDescription.Single(motion.description),
            isError = motion.isInError,
        )

        if (motion is GestureMotionUiState.Intermediate && motion.isExpanded) {
            ActionIconButton(
                icon = R.drawable.ic_move_up,
                contentDescription = null,
                onClick = { callbacks.onMoveUpClicked(motion.id) },
                style = IconButtonStyle.Outlined,
                enabled = motion.canMoveUp,
            )
            ActionIconButton(
                icon = R.drawable.ic_move_down,
                contentDescription = null,
                onClick = { callbacks.onMoveDownClicked(motion.id) },
                style = IconButtonStyle.Outlined,
                enabled = motion.canMoveDown,
            )
            ActionIconButton(
                icon = R.drawable.ic_delete,
                contentDescription = null,
                onClick = { callbacks.onDeleteClicked(motion.id) },
                style = IconButtonStyle.Outlined,
            )
        }

        if (isExpandable) {
            ActionIconButton(
                icon = if (motion.isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down,
                contentDescription = null,
                onClick = { callbacks.onExpandToggled(motion.id) },
            )
        }
    }
}

@Composable
private fun PositionFields(
    motionId: Identifier,
    position: GesturePositionUiState,
    isConditionSelectionVisible: Boolean,
    offsetDescription: String,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    callbacks: GestureMotionCallbacks,
) {
    GesturePositionField(
        position = position,
        isConditionSelectionVisible = isConditionSelectionVisible,
        bitmapProvider = bitmapProvider,
        onXChanged = { callbacks.onXChanged(motionId, it) },
        onYChanged = { callbacks.onYChanged(motionId, it) },
        onXCounterClicked = { callbacks.onXCounterClicked(motionId) },
        onYCounterClicked = { callbacks.onYCounterClicked(motionId) },
        onSelectPositionClicked = { callbacks.onSelectPositionClicked(motionId) },
        onConditionButtonClicked = {
            callbacks.onConditionButtonClicked(motionId, position is GesturePositionUiState.OnCondition)
        },
        onConditionClicked = { callbacks.onConditionClicked(motionId) },
    )

    Column {
        HorizontalFieldDivider()
        SelectorField(
            title = stringResource(R.string.field_click_offset_title),
            onClick = { callbacks.onOffsetClicked(motionId) },
            description = FieldDescription.Single(offsetDescription),
        )
    }
}

@Composable
private fun DurationField(value: String, isError: Boolean, onValueChanged: (String) -> Unit) {
    TextInputField(
        value = value,
        onValueChange = onValueChanged,
        label = stringResource(R.string.field_title_duration_ms),
        isError = isError,
        inputTransformation = InputTransformation.digits().then(InputTransformation.maxLength(DURATION_MAX_LENGTH)),
    )
}

@Composable
private fun ReleaseFields(release: GestureMotionUiState.Release, callbacks: GestureMotionCallbacks) {
    DropdownField(
        items = releaseWhenItems,
        selectedItem = release.releaseWhen,
        onItemSelected = { callbacks.onReleaseWhenSelected(release.id, it) },
        label = stringResource(R.string.field_gesture_release_when_title),
    )

    if (release.holdDurationMs != null) {
        TextInputField(
            value = release.holdDurationMs,
            onValueChange = { callbacks.onHoldDurationChanged(release.id, it) },
            label = stringResource(R.string.field_gesture_release_hold_duration_title),
            isError = release.holdDurationError,
            inputTransformation = InputTransformation.digits()
                .then(InputTransformation.maxLength(HOLD_DURATION_MAX_LENGTH)),
        )
    }

    ContentCard(modifier = Modifier.fillMaxWidth(), style = CardStyle.Filled) {
        Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
            Text(text = release.releaseWhenDescription, style = KlickrTheme.typography.fieldTitle)
            Text(
                text = stringResource(R.string.field_gesture_release_hold_behaviour),
                style = KlickrTheme.typography.fieldDescription,
            )
        }
    }
}

private fun GestureMotionUiState.titleRes(): Int =
    when (this) {
        is GestureMotionUiState.Press -> R.string.item_title_gesture_press
        is GestureMotionUiState.Move -> R.string.item_title_gesture_move
        is GestureMotionUiState.Wait -> R.string.item_title_gesture_wait
        is GestureMotionUiState.Release -> R.string.item_title_gesture_release
    }

/** Enough digits for the maximum duration of a gesture. */
internal val DURATION_MAX_LENGTH: Int = Gesture.GESTURE_MAXIMUM_DURATION_MS.toString().length
private val HOLD_DURATION_MAX_LENGTH: Int = Hold.ForDuration.MAXIMUM_DURATION_MS.toString().length

internal fun previewGestureMotionCallbacks() = GestureMotionCallbacks(
    onExpandToggled = {},
    onMoveUpClicked = {},
    onMoveDownClicked = {},
    onDeleteClicked = {},
    onDurationChanged = { _, _ -> },
    onXChanged = { _, _ -> },
    onYChanged = { _, _ -> },
    onXCounterClicked = {},
    onYCounterClicked = {},
    onSelectPositionClicked = {},
    onConditionButtonClicked = { _, _ -> },
    onConditionClicked = {},
    onOffsetClicked = {},
    onReleaseWhenSelected = { _, _ -> },
    onHoldDurationChanged = { _, _ -> },
)

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GestureMotionCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
            ) {
                listOf(
                    previewPressUiState(isExpanded = false),
                    previewPressUiState(isExpanded = true).copy(
                        isInError = true,
                        position = GesturePositionUiState.OnCondition(
                            condition = null,
                            isConditionSelectable = true,
                            inError = true,
                        ),
                    ),
                    previewMoveUiState(isExpanded = true).copy(canMoveDown = true),
                    GestureMotionUiState.Wait(
                        id = Identifier(id = 4L),
                        isExpanded = false,
                        description = "Wait for 0 ms",
                        isInError = true,
                        canMoveUp = true,
                        canMoveDown = false,
                        durationMs = "0",
                        durationError = true,
                    ),
                    previewReleaseUiState(isExpanded = true).copy(
                        releaseWhen = ReleaseWhenItem.ForDuration,
                        releaseWhenDescription = "Release the finger after 1000 ms.",
                        holdDurationMs = "1000",
                    ),
                ).forEach { motion ->
                    GestureMotionCard(
                        motion = motion,
                        bitmapProvider = { null },
                        callbacks = previewGestureMotionCallbacks(),
                    )
                }
            }
        }
    }
}
