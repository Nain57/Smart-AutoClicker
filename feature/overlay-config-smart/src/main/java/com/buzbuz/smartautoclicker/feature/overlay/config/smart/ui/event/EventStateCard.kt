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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.LocalDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.ProvideDialogSizeClass
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.isTwoPanes
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.HorizontalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dividers.VerticalFieldDivider
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.SwitchField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.digits
import com.buzbuz.smartautoclicker.core.common.designsystem.components.text.FieldDescription
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R


@Composable
internal fun EventStateCard(
    uiState: EventDialogUiState,
    onEnabledOnStartClicked: () -> Unit,
    onKeepDetectingClicked: () -> Unit,
    onCooldownClicked: () -> Unit,
    onCooldownValueChanged: (String) -> Unit,
    onCooldownUnitSelected: (TimeUnitDropdownItem) -> Unit,
) {
    val isTwoPanes = LocalDialogSizeClass.current.isTwoPanes

    EventSectionCard(
        title = stringResource(R.string.menu_item_title_state),
        color = R.color.event_state_color,
    ) {
        if (uiState !is EventDialogUiState.Screen) {
            InitialStateField(
                enabledOnStart = uiState.enabledOnStart,
                onEnabledOnStartClicked = onEnabledOnStartClicked,
            )
            return@EventSectionCard
        }

        if (isTwoPanes) {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InitialStateField(
                    enabledOnStart = uiState.enabledOnStart,
                    onEnabledOnStartClicked = onEnabledOnStartClicked,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = KlickrTheme.spacing.s),
                )
                VerticalFieldDivider()
                KeepDetectingField(
                    keepDetecting = uiState.keepDetecting,
                    onKeepDetectingClicked = onKeepDetectingClicked,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = KlickrTheme.spacing.s),
                )
            }

            HorizontalFieldDivider()

            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CooldownSwitch(
                    isEnabled = uiState.cooldown.isEnabled,
                    onCooldownClicked = onCooldownClicked,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = KlickrTheme.spacing.s),
                )
                VerticalFieldDivider()
                CooldownInput(
                    cooldown = uiState.cooldown,
                    onCooldownValueChanged = onCooldownValueChanged,
                    onCooldownUnitSelected = onCooldownUnitSelected,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = KlickrTheme.spacing.s),
                )
            }
        } else {
            InitialStateField(
                enabledOnStart = uiState.enabledOnStart,
                onEnabledOnStartClicked = onEnabledOnStartClicked,
            )
            HorizontalFieldDivider()
            KeepDetectingField(
                keepDetecting = uiState.keepDetecting,
                onKeepDetectingClicked = onKeepDetectingClicked,
            )
            HorizontalFieldDivider()
            CooldownSwitch(
                isEnabled = uiState.cooldown.isEnabled,
                onCooldownClicked = onCooldownClicked,
            )
            CooldownInput(
                cooldown = uiState.cooldown,
                onCooldownValueChanged = onCooldownValueChanged,
                onCooldownUnitSelected = onCooldownUnitSelected,
            )
        }
    }
}

@Composable
private fun InitialStateField(
    enabledOnStart: Boolean,
    onEnabledOnStartClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SwitchField(
        title = stringResource(R.string.field_event_state_title),
        checked = enabledOnStart,
        onCheckedChange = { onEnabledOnStartClicked() },
        modifier = modifier.tutorialMonitored(MonitoredViewType.EVENT_DIALOG_FIELD_INITIAL_STATE),
        description = FieldDescription.Stable(
            texts = listOf(
                stringResource(R.string.field_event_state_desc_disabled),
                stringResource(R.string.field_event_state_desc_enabled),
            ),
            selectedIndex = if (enabledOnStart) 1 else 0,
        ),
    )
}

@Composable
private fun KeepDetectingField(
    keepDetecting: Boolean,
    onKeepDetectingClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SwitchField(
        title = stringResource(R.string.field_event_keep_detecting_title),
        checked = keepDetecting,
        onCheckedChange = { onKeepDetectingClicked() },
        modifier = modifier,
        description = FieldDescription.Stable(
            texts = listOf(
                stringResource(R.string.field_event_keep_detecting_desc_disabled),
                stringResource(R.string.field_event_keep_detecting_desc_enabled),
            ),
            selectedIndex = if (keepDetecting) 1 else 0,
        ),
    )
}

@Composable
private fun CooldownSwitch(
    isEnabled: Boolean,
    onCooldownClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SwitchField(
        title = stringResource(R.string.field_event_cooldown_title),
        checked = isEnabled,
        onCheckedChange = { onCooldownClicked() },
        modifier = modifier,
        description = FieldDescription.Single(stringResource(R.string.field_event_cooldown_desc)),
    )
}

@Composable
private fun CooldownInput(
    cooldown: CooldownUiState,
    onCooldownValueChanged: (String) -> Unit,
    onCooldownUnitSelected: (TimeUnitDropdownItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(vertical = KlickrTheme.spacing.s),
        horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextInputField(
            value = cooldown.value,
            onValueChange = onCooldownValueChanged,
            label = stringResource(R.string.field_event_cooldown_edit_label),
            modifier = Modifier.weight(0.5f),
            enabled = cooldown.isEnabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            inputTransformation = InputTransformation.digits()
                .then(InputTransformation.maxLength(COOLDOWN_VALUE_MAX_LENGTH)),
        )

        TimeUnitDropdownField(
            selectedUnit = cooldown.unit,
            onUnitSelected = onCooldownUnitSelected,
            modifier = Modifier.weight(0.5f),
            units = cooldownTimeUnits,
            enabled = cooldown.isEnabled,
        )
    }
}

private const val COOLDOWN_VALUE_MAX_LENGTH = 9

@ScreenPreviews
@Composable
private fun EventStateCardPreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ProvideDialogSizeClass {
                Column(
                    modifier = Modifier.padding(KlickrTheme.spacing.l),
                    verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                ) {
                    EventStateCard(
                        uiState = EventDialogUiState.Screen(
                            canBeSaved = true,
                            name = "Collect the daily reward",
                            nameError = false,
                            enabledOnStart = true,
                            conditionOperator = AND,
                            actions = emptyList(),
                            conditions = emptyList(),
                            keepDetecting = false,
                            cooldown = CooldownUiState(isEnabled = true, value = "5", unit = TimeUnitDropdownItem.Seconds),
                            canTryEvent = true,
                        ),
                        onEnabledOnStartClicked = {},
                        onKeepDetectingClicked = {},
                        onCooldownClicked = {},
                        onCooldownValueChanged = {},
                        onCooldownUnitSelected = {},
                    )
                    EventStateCard(
                        uiState = EventDialogUiState.Trigger(
                            canBeSaved = true,
                            name = "On timer",
                            nameError = false,
                            enabledOnStart = false,
                            conditionOperator = AND,
                            actions = emptyList(),
                            conditions = emptyList(),
                        ),
                        onEnabledOnStartClicked = {},
                        onKeepDetectingClicked = {},
                        onCooldownClicked = {},
                        onCooldownValueChanged = {},
                        onCooldownUnitSelected = {},
                    )
                }
            }
        }
    }
}