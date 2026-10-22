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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.position

import android.content.res.Configuration
import android.graphics.Bitmap

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.DataDisplayField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SelectorField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputWithButtonField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.rememberSyncedTextFieldState
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.ScreenConditionThumbnail
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.previewImageCondition
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.condition.previewScreenConditionItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.position.GesturePositionUiState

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
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.m),
    ) {
        when (position) {
            is GesturePositionUiState.Coordinates -> {
                CoordinateField(
                    value = position.x,
                    label = stringResource(R.string.field_title_position_x),
                    onValueChanged = onXChanged,
                    onCounterClicked = onXCounterClicked,
                )
                CoordinateField(
                    value = position.y,
                    label = stringResource(R.string.field_title_position_y),
                    onValueChanged = onYChanged,
                    onCounterClicked = onYCounterClicked,
                )
            }

            is GesturePositionUiState.OnCondition -> PositionConditionField(
                position = position,
                bitmapProvider = bitmapProvider,
                onClick = onConditionClicked,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s)) {
            IconTextButton(
                icon = R.drawable.ic_position,
                text = stringResource(R.string.button_title_position),
                onClick = onSelectPositionClicked,
                modifier = selectPositionButtonModifier.weight(1f),
                style = IconTextButtonStyle.FilledTonal,
            )

            if (isConditionSelectionVisible) {
                val isOnCondition = position is GesturePositionUiState.OnCondition
                IconTextButton(
                    icon = if (isOnCondition) R.drawable.ic_cancel else R.drawable.ic_screen_event,
                    text = stringResource(
                        if (isOnCondition) R.string.button_title_condition_remove
                        else R.string.button_title_condition_pick
                    ),
                    onClick = onConditionButtonClicked,
                    modifier = conditionButtonModifier.weight(1f),
                    style = IconTextButtonStyle.FilledTonal,
                )
            }
        }
    }
}

/**
 * A coordinate, with a button to use a counter value instead. The field loses the focus when the button is clicked,
 * as a focused field doesn't display the updates of [value].
 */
@Composable
private fun CoordinateField(
    value: String,
    label: String,
    onValueChanged: (String) -> Unit,
    onCounterClicked: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }

    TextInputWithButtonField(
        state = rememberSyncedTextFieldState(value, onValueChanged, interactionSource),
        label = label,
        buttonIcon = R.drawable.ic_append_counter,
        onButtonClick = {
            focusManager.clearFocus()
            onCounterClicked()
        },
        inputTransformation = CoordinateInputTransformation.then(InputTransformation.maxLength(COORDINATE_MAX_LENGTH)),
        interactionSource = interactionSource,
    )
}

/** The condition clicked on, selecting another one when clicked if the user must pick it. */
@Composable
private fun PositionConditionField(
    position: GesturePositionUiState.OnCondition,
    bitmapProvider: suspend (ScreenCondition.Image) -> Bitmap?,
    onClick: () -> Unit,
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
    val icon: @Composable () -> Unit = {
        val condition = position.condition
        when {
            position.inError -> Icon(
                painter = painterResource(R.drawable.ic_cancel),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
            condition != null -> ScreenConditionThumbnail(
                visualization = condition.visualization,
                bitmapProvider = bitmapProvider,
                modifier = Modifier.size(ConditionThumbnailSize),
            )
            else -> Icon(painter = painterResource(R.drawable.ic_screen_event), contentDescription = null)
        }
    }

    if (position.isConditionSelectable) {
        SelectorField(
            title = title,
            onClick = onClick,
            description = description,
            isError = position.inError,
            icon = icon,
        )
    } else {
        DataDisplayField(title = title, description = description, icon = icon)
    }
}

/**
 * Accepts only digits. A counter reference can't be edited, any input on it replaces it with the typed digits, or
 * clears it if the reference itself was modified.
 */
private object CoordinateInputTransformation : InputTransformation {

    override val keyboardOptions: KeyboardOptions =
        KeyboardOptions(keyboardType = KeyboardType.Number)

    override fun TextFieldBuffer.transformInput() {
        val original = originalText.toString()
        val text = asCharSequence().toString()

        val typed =
            if (!original.isCounterReference()) text
            else if (text.contains(original)) text.replaceFirst(original, "")
            else ""

        if (!typed.all(Char::isDigit)) revertAllChanges()
        else if (typed != text) replace(0, length, typed)
    }

    private fun String.isCounterReference(): Boolean =
        length > 2 && first() == '{' && last() == '}'
}

/** Enough digits for any screen size, and keeps the value in an Int. */
private const val COORDINATE_MAX_LENGTH = 5
private val ConditionThumbnailSize = 40.dp

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GesturePositionFieldPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(KlickrTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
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
        }
    }
}
