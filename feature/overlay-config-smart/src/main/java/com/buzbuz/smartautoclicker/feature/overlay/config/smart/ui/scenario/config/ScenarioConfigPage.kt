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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.VerticalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.decimal
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toNaturalDisplayString

import kotlin.math.roundToInt

/** The configuration of the scenario itself: its name and its detection parameters. */
@Composable
internal fun ScenarioConfigPage(viewModel: ScenarioConfigViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ScenarioConfig(
        uiState = uiState ?: return,
        onNameChanged = viewModel::setScenarioName,
        onRandomizationClicked = viewModel::toggleRandomization,
        onKeepScreenOnClicked = viewModel::toggleKeepScreenOn,
        onFpsLimitClicked = viewModel::toggleFpsLimiter,
        onComputeRateChanged = { text -> text.toDoubleOrNull()?.let(viewModel::setComputeRate) },
        onComputeRateUnitSelected = viewModel::setComputeRateUnit,
        onQualityDecreased = viewModel::decreaseDetectionQuality,
        onQualityIncreased = viewModel::increaseDetectionQuality,
        onQualityChanged = viewModel::setDetectionQuality,
    )
}

@Composable
internal fun ScenarioConfig(
    uiState: ScenarioConfigUiState,
    onNameChanged: (String) -> Unit,
    onRandomizationClicked: () -> Unit,
    onKeepScreenOnClicked: () -> Unit,
    onFpsLimitClicked: () -> Unit,
    onComputeRateChanged: (String) -> Unit,
    onComputeRateUnitSelected: (ComputeRateUnitDropdownItem) -> Unit,
    onQualityDecreased: () -> Unit,
    onQualityIncreased: () -> Unit,
    onQualityChanged: (Int) -> Unit,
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
            inputTransformation = InputTransformation.maxLengthReject(integerResource(R.integer.name_max_length)),
        )

        if (isTwoPanes) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                AntiDetectionCard(
                    checked = uiState.randomizeChecked,
                    onClicked = onRandomizationClicked,
                    modifier = Modifier
                        .weight(1f),
                )
                KeepScreenOnCard(
                    checked = uiState.keepScreenOnChecked,
                    onClicked = onKeepScreenOnClicked,
                    modifier = Modifier
                        .weight(1f),
                )
            }
        } else {
            AntiDetectionCard(
                checked = uiState.randomizeChecked,
                onClicked = onRandomizationClicked,
                modifier = Modifier.fillMaxWidth(),
            )
            KeepScreenOnCard(
                checked = uiState.keepScreenOnChecked,
                onClicked = onKeepScreenOnClicked,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ComputeRateCard(
            state = uiState.computeRateState,
            isTwoPanes = isTwoPanes,
            onFpsLimitClicked = onFpsLimitClicked,
            onComputeRateChanged = onComputeRateChanged,
            onComputeRateUnitSelected = onComputeRateUnitSelected,
        )

        DetectionQualityCard(
            state = uiState.qualityUiState,
            isTwoPanes = isTwoPanes,
            onQualityDecreased = onQualityDecreased,
            onQualityIncreased = onQualityIncreased,
            onQualityChanged = onQualityChanged,
        )
    }
}

@Composable
private fun AntiDetectionCard(
    checked: Boolean,
    onClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier) {
        SwitchField(
            title = stringResource(R.string.input_field_label_anti_detection),
            checked = checked,
            onCheckedChange = { onClicked() },
            description = FieldDescription.Stable(
                texts = listOf(
                    stringResource(R.string.dropdown_helper_text_anti_detection_disabled),
                    stringResource(R.string.dropdown_helper_text_anti_detection_enabled),
                ),
                selectedIndex = if (checked) 1 else 0,
            ),
        )
    }
}

@Composable
private fun KeepScreenOnCard(
    checked: Boolean,
    onClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier) {
        SwitchField(
            title = stringResource(R.string.field_scenario_keep_screen_on_title),
            checked = checked,
            onCheckedChange = { onClicked() },
            description = FieldDescription.Stable(
                texts = listOf(
                    stringResource(R.string.field_scenario_keep_screen_on_disabled),
                    stringResource(R.string.field_scenario_keep_screen_on_enabled),
                ),
                selectedIndex = if (checked) 1 else 0,
            ),
        )
    }
}

@Composable
private fun ComputeRateCard(
    state: ComputeRateLimitUiState,
    isTwoPanes: Boolean,
    onFpsLimitClicked: () -> Unit,
    onComputeRateChanged: (String) -> Unit,
    onComputeRateUnitSelected: (ComputeRateUnitDropdownItem) -> Unit,
) {
    ContentCard(modifier = Modifier.fillMaxWidth()) {
        if (isTwoPanes) {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ComputeRateSwitch(
                    isEnabled = state.isEnabled,
                    onFpsLimitClicked = onFpsLimitClicked,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = KlickrTheme.spacing.s),
                )
                VerticalFieldDivider()
                ComputeRateInput(
                    state = state,
                    onComputeRateChanged = onComputeRateChanged,
                    onComputeRateUnitSelected = onComputeRateUnitSelected,
                    modifier = Modifier.weight(1f).padding(start = KlickrTheme.spacing.s),
                )
            }
        } else {
            ComputeRateSwitch(
                isEnabled = state.isEnabled,
                onFpsLimitClicked = onFpsLimitClicked,
            )
            ComputeRateInput(
                state = state,
                onComputeRateChanged = onComputeRateChanged,
                onComputeRateUnitSelected = onComputeRateUnitSelected,
            )
        }
    }
}

@Composable
private fun ComputeRateSwitch(
    isEnabled: Boolean,
    onFpsLimitClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SwitchField(
        title = stringResource(R.string.field_scenario_fps_limit_title),
        checked = isEnabled,
        onCheckedChange = { onFpsLimitClicked() },
        modifier = modifier,
        description = FieldDescription.Single(stringResource(R.string.field_scenario_fps_limit_desc)),
    )
}

@Composable
private fun ComputeRateInput(
    state: ComputeRateLimitUiState,
    onComputeRateChanged: (String) -> Unit,
    onComputeRateUnitSelected: (ComputeRateUnitDropdownItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(vertical = KlickrTheme.spacing.s),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextInputField(
            value =
                if (state.isEnabled) state.value.toNaturalDisplayString()
                else stringResource(R.string.field_scenario_fps_limit_disable_rate),
            onValueChange = onComputeRateChanged,
            label = stringResource(R.string.field_scenario_fps_rate_label),
            modifier = Modifier.weight(0.55f),
            enabled = state.isEnabled,
            inputTransformation = InputTransformation.decimal(allowNegative = false),
        )

        Text(text = "/", style = MaterialTheme.typography.headlineMedium)

        DropdownField(
            items = allComputeRateUnitDropdownItems(),
            selectedItem = state.unit,
            onItemSelected = onComputeRateUnitSelected,
            modifier = Modifier.weight(0.45f),
            label = stringResource(R.string.field_scenario_fps_rate_unit_label),
            enabled = state.isEnabled,
        )
    }
}

@Composable
private fun DetectionQualityCard(
    state: DetectionQualityUiState,
    isTwoPanes: Boolean,
    onQualityDecreased: () -> Unit,
    onQualityIncreased: () -> Unit,
    onQualityChanged: (Int) -> Unit,
) {
    ContentCard(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.field_scenario_quality_title),
    ) {
        if (isTwoPanes) {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DetectionQualitySelector(
                    state = state,
                    onQualityDecreased = onQualityDecreased,
                    onQualityIncreased = onQualityIncreased,
                    onQualityChanged = onQualityChanged,
                    modifier = Modifier.weight(1f),
                )
                VerticalFieldDivider()
                DetectionQualityDescription(modifier = Modifier.weight(1f))
            }
        } else {
            DetectionQualitySelector(
                state = state,
                onQualityDecreased = onQualityDecreased,
                onQualityIncreased = onQualityIncreased,
                onQualityChanged = onQualityChanged,
            )
            HorizontalFieldDivider()
            DetectionQualityDescription()
        }
    }
}

@Composable
private fun DetectionQualitySelector(
    state: DetectionQualityUiState,
    onQualityDecreased: () -> Unit,
    onQualityIncreased: () -> Unit,
    onQualityChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = KlickrTheme.spacing.s),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionIconButton(
                icon = R.drawable.ds_ic_chevron_left,
                contentDescription = null,
                onClick = onQualityDecreased,
                style = IconButtonStyle.FilledTonal,
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = state.displayText,
                    modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.s),
                    style = KlickrTheme.typography.listItemTitle,
                )
            }

            ActionIconButton(
                icon = R.drawable.ds_ic_chevron_right,
                contentDescription = null,
                onClick = onQualityIncreased,
                style = IconButtonStyle.FilledTonal,
            )
        }

        // No steps to avoid drawing a tick per value on large ranges, the value is rounded instead.
        // Not rememberSliderState: it ignores later value/range changes, but this slider is controlled by the caller.
        val trackRange = state.min..maxOf(state.min, state.max)
        val sliderState = remember(trackRange) { SliderState(value = state.qualityValue, trackRange = trackRange) }
        sliderState.value = state.qualityValue

        Slider(
            state = sliderState,
            onValueChange = { onQualityChanged(it.roundToInt()) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = KlickrTheme.spacing.s),
        )
    }
}

@Composable
private fun DetectionQualityDescription(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.field_scenario_quality_description),
        modifier = modifier.padding(vertical = KlickrTheme.spacing.m),
        style = KlickrTheme.typography.fieldDescription,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@ScreenPreviews
@Composable
private fun ScenarioConfigPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ProvideDialogSizeClass {
                ScenarioConfig(
                    uiState = ScenarioConfigUiState(
                        name = "My scenario",
                        randomizeChecked = true,
                        keepScreenOnChecked = false,
                        computeRateState = ComputeRateLimitUiState(
                            isEnabled = true,
                            value = 30.0,
                            maxValue = 1000.0,
                            unit = ComputeRateUnitDropdownItem.Second,
                        ),
                        qualityUiState = DetectionQualityUiState(
                            displayText = "1200 x 540",
                            qualityValue = 1200f,
                            min = 400f,
                            max = 2400f,
                        ),
                    ),
                    onNameChanged = {},
                    onRandomizationClicked = {},
                    onKeepScreenOnClicked = {},
                    onFpsLimitClicked = {},
                    onComputeRateChanged = {},
                    onComputeRateUnitSelected = {},
                    onQualityDecreased = {},
                    onQualityIncreased = {},
                    onQualityChanged = {},
                )
            }
        }
    }
}
