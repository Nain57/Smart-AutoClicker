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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.scenario.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputWithButtonField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DUMB_SCENARIO_MAX_DURATION_MINUTES
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MAX_VALUE
import com.buzbuz.smartautoclicker.feature.dumb.config.R

/** The configuration of the dumb scenario itself: its name, its repetition and its duration. */
@Composable
internal fun DumbScenarioConfigPage(viewModel: DumbScenarioConfigViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DumbScenarioConfig(
        uiState = uiState ?: return,
        onNameChanged = viewModel::setDumbScenarioName,
        onRepeatCountChanged = viewModel::setRepeatCount,
        onRepeatInfiniteClicked = viewModel::toggleInfiniteRepeat,
        onMaxDurationChanged = viewModel::setMaxDurationMinutes,
        onMaxDurationInfiniteClicked = viewModel::toggleInfiniteMaxDuration,
        onRandomizationClicked = viewModel::toggleRandomization,
    )
}

@Composable
internal fun DumbScenarioConfig(
    uiState: DumbScenarioConfigUiState,
    onNameChanged: (String) -> Unit,
    onRepeatCountChanged: (String) -> Unit,
    onRepeatInfiniteClicked: () -> Unit,
    onMaxDurationChanged: (String) -> Unit,
    onMaxDurationInfiniteClicked: () -> Unit,
    onRandomizationClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTwoPanes = LocalDialogSizeClass.current.isTwoPanes

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
    ) {
        TextInputField(
            value = uiState.name,
            onValueChange = onNameChanged,
            label = stringResource(R.string.input_field_label_scenario_name),
            isError = uiState.isNameInError,
            inputTransformation = InputTransformation.maxLength(integerResource(R.integer.name_max_length)),
        )

        if (isTwoPanes) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                RepeatCountField(uiState.repeat, onRepeatCountChanged, onRepeatInfiniteClicked, Modifier.weight(1f))
                MaxDurationField(uiState.maxDuration, onMaxDurationChanged, onMaxDurationInfiniteClicked, Modifier.weight(1f))
            }
        } else {
            RepeatCountField(uiState.repeat, onRepeatCountChanged, onRepeatInfiniteClicked)
            MaxDurationField(uiState.maxDuration, onMaxDurationChanged, onMaxDurationInfiniteClicked)
        }

        ContentCard(modifier = Modifier.fillMaxWidth()) {
            SwitchField(
                title = stringResource(R.string.input_field_label_anti_detection),
                checked = uiState.randomizeChecked,
                onCheckedChange = { onRandomizationClicked() },
                description = FieldDescription.Stable(
                    texts = listOf(
                        stringResource(R.string.dropdown_helper_text_anti_detection_disabled),
                        stringResource(R.string.dropdown_helper_text_anti_detection_enabled),
                    ),
                    selectedIndex = if (uiState.randomizeChecked) 1 else 0,
                ),
            )
        }
    }
}

@Composable
private fun RepeatCountField(
    state: InfiniteValueUiState,
    onValueChanged: (String) -> Unit,
    onInfiniteClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InfiniteValueField(
        state = state,
        label = stringResource(R.string.input_field_label_repeat_count),
        maxLength = REPEAT_COUNT_MAX_LENGTH,
        onValueChanged = onValueChanged,
        onInfiniteClicked = onInfiniteClicked,
        modifier = modifier,
    )
}

@Composable
private fun MaxDurationField(
    state: InfiniteValueUiState,
    onValueChanged: (String) -> Unit,
    onInfiniteClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InfiniteValueField(
        state = state,
        label = stringResource(R.string.input_field_label_maximum_duration),
        maxLength = MAX_DURATION_MAX_LENGTH,
        onValueChanged = onValueChanged,
        onInfiniteClicked = onInfiniteClicked,
        modifier = modifier,
    )
}

@Composable
private fun InfiniteValueField(
    state: InfiniteValueUiState,
    label: String,
    maxLength: Int,
    onValueChanged: (String) -> Unit,
    onInfiniteClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextInputWithButtonField(
        value = state.value,
        onValueChange = onValueChanged,
        label = label,
        buttonIcon = R.drawable.ic_infinite,
        onButtonClick = onInfiniteClicked,
        modifier = modifier,
        buttonChecked = state.isInfinite,
        isError = state.isInError,
        inputTransformation = InputTransformation.digits().then(InputTransformation.maxLength(maxLength)),
    )
}

private val REPEAT_COUNT_MAX_LENGTH = REPEAT_COUNT_MAX_VALUE.toString().length
private val MAX_DURATION_MAX_LENGTH = DUMB_SCENARIO_MAX_DURATION_MINUTES.toString().length

@ScreenPreviews
@Composable
private fun DumbScenarioConfigPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ProvideDialogSizeClass {
                DumbScenarioConfig(
                    uiState = DumbScenarioConfigUiState(
                        name = "My scenario",
                        isNameInError = false,
                        repeat = InfiniteValueUiState(value = "0", isInError = true, isInfinite = false),
                        maxDuration = InfiniteValueUiState(value = "10", isInError = false, isInfinite = true),
                        randomizeChecked = true,
                    ),
                    onNameChanged = {},
                    onRepeatCountChanged = {},
                    onRepeatInfiniteClicked = {},
                    onMaxDurationChanged = {},
                    onMaxDurationInfiniteClicked = {},
                    onRandomizationClicked = {},
                )
            }
        }
    }
}
