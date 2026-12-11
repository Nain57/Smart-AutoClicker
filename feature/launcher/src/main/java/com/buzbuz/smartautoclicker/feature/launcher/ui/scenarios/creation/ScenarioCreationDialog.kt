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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.creation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.CardStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * Creates a new empty scenario, letting the user choose its name and type.
 *
 * @param onDismiss closes the dialog. Called by the user, or once the scenario is created.
 */
@Composable
fun ScenarioCreationScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScenarioCreationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(uiState.isCreated) {
        if (uiState.isCreated) currentOnDismiss()
    }

    ScenarioCreationDialog(
        uiState = uiState,
        onSaveClicked = viewModel::createScenario,
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onNameChanged = viewModel::setName,
        onTypeClicked = viewModel::setSelectedType,
        modifier = modifier,
    )
}

@Composable
internal fun ScenarioCreationDialog(
    uiState: ScenarioCreationUiState,
    onSaveClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onNameChanged: (String) -> Unit,
    onTypeClicked: (ScenarioType) -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogScaffold(
        title = stringResource(R.string.dialog_title_add_scenario),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ds_ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
                enabled = uiState.canBeSaved,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            TextInputField(
                value = uiState.name,
                onValueChange = onNameChanged,
                label = stringResource(R.string.input_field_label_scenario_name),
                isError = uiState.nameError,
                inputTransformation = InputTransformation.maxLengthReject(integerResource(R.integer.name_max_length)),
            )

            ScenarioType.entries.forEach { type ->
                ScenarioTypeCard(
                    type = type,
                    isSelected = type == uiState.selectedType,
                    showPaidLimitationWarning = uiState.showPaidLimitationWarning && type == ScenarioType.SMART,
                    onClick = { onTypeClicked(type) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ScenarioTypeCard(
    type: ScenarioType,
    isSelected: Boolean,
    showPaidLimitationWarning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ContentCard(
        modifier = modifier.semantics { selected = isSelected },
        style = CardStyle.Outlined,
        onClick = onClick,
        border =
            if (isSelected) BorderStroke(SelectedCardBorderWidth, MaterialTheme.colorScheme.primary)
            else null,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.s),
        ) {
            Icon(painter = painterResource(type.icon), contentDescription = null)
            Text(
                text = stringResource(type.title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
            )
            RadioButton(selected = isSelected, onClick = null)
        }

        Text(
            text = stringResource(type.description),
            modifier = Modifier.padding(top = KlickrTheme.spacing.xs),
            style = KlickrTheme.typography.fieldDescription,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (showPaidLimitationWarning) {
            Text(
                text = stringResource(R.string.item_desc_smart_scenario_pro_mode),
                modifier = Modifier.padding(top = KlickrTheme.spacing.xs),
                style = KlickrTheme.typography.fieldDescription,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

private val SelectedCardBorderWidth = 2.dp

@ScreenPreviews
@Composable
private fun ScenarioCreationDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ScenarioCreationDialog(
            uiState = ScenarioCreationUiState(
                name = "New scenario",
                nameError = false,
                selectedType = ScenarioType.SMART,
                showPaidLimitationWarning = true,
                canBeSaved = true,
                isCreated = false,
            ),
            onSaveClicked = {},
            onDismissClicked = {},
            onNameChanged = {},
            onTypeClicked = {},
        )
    }
}
