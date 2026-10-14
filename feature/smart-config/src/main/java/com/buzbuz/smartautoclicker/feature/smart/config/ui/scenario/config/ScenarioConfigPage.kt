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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.config

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.DropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toNaturalDisplayString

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
            inputTransformation = InputTransformation.maxLength(integerResource(R.integer.name_max_length)),
        )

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

        ContentCard(modifier = Modifier.fillMaxWidth()) {
            SwitchField(
                title = stringResource(R.string.field_scenario_keep_screen_on_title),
                checked = uiState.keepScreenOnChecked,
                onCheckedChange = { onKeepScreenOnClicked() },
                description = FieldDescription.Stable(
                    texts = listOf(
                        stringResource(R.string.field_scenario_keep_screen_on_disabled),
                        stringResource(R.string.field_scenario_keep_screen_on_enabled),
                    ),
                    selectedIndex = if (uiState.keepScreenOnChecked) 1 else 0,
                ),
            )
        }

        ComputeRateCard(
            state = uiState.computeRateState,
            onFpsLimitClicked = onFpsLimitClicked,
            onComputeRateChanged = onComputeRateChanged,
            onComputeRateUnitSelected = onComputeRateUnitSelected,
        )

        DetectionQualityCard(
            state = uiState.qualityUiState,
            onQualityDecreased = onQualityDecreased,
            onQualityIncreased = onQualityIncreased,
            onQualityChanged = onQualityChanged,
        )
    }
}

@Composable
private fun ComputeRateCard(
    state: ComputeRateLimitUiState,
    onFpsLimitClicked: () -> Unit,
    onComputeRateChanged: (String) -> Unit,
    onComputeRateUnitSelected: (ComputeRateUnitDropdownItem) -> Unit,
) {
    ContentCard(modifier = Modifier.fillMaxWidth()) {
        SwitchField(
            title = stringResource(R.string.field_scenario_fps_limit_title),
            checked = state.isEnabled,
            onCheckedChange = { onFpsLimitClicked() },
            description = FieldDescription.Single(stringResource(R.string.field_scenario_fps_limit_desc)),
        )

        Row(
            modifier = Modifier.padding(vertical = KlickrTheme.spacing.s),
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
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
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
}

@Composable
private fun DetectionQualityCard(
    state: DetectionQualityUiState,
    onQualityDecreased: () -> Unit,
    onQualityIncreased: () -> Unit,
    onQualityChanged: (Int) -> Unit,
) {
    ContentCard(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.field_scenario_quality_title),
    ) {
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
        Slider(
            value = state.qualityValue,
            onValueChange = { onQualityChanged(it.roundToInt()) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = KlickrTheme.spacing.s),
            valueRange = state.min..maxOf(state.min, state.max),
        )

        HorizontalFieldDivider()

        Text(
            text = stringResource(R.string.field_scenario_quality_description),
            modifier = Modifier.padding(vertical = KlickrTheme.spacing.m),
            style = KlickrTheme.typography.fieldDescription,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScenarioConfigPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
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
