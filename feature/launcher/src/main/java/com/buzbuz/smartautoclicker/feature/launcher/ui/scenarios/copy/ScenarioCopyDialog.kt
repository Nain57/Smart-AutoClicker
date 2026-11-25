/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.copy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed

import com.buzbuz.smartautoclicker.feature.launcher.R
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.common.ScenarioNameDialog

/**
 * Copies a scenario, letting the user choose the name of the copy.
 *
 * @param onDismiss closes the dialog. Called by the user, or once the scenario is copied.
 */
@Composable
fun ScenarioCopyScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScenarioCopyViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(uiState.isCopied) {
        if (uiState.isCopied) currentOnDismiss()
    }

    ScenarioNameDialog(
        title = stringResource(R.string.dialog_title_copy_scenario),
        name = uiState.name,
        nameError = uiState.nameError,
        confirmEnabled = uiState.canBeSaved,
        onNameChanged = viewModel::setName,
        onConfirmClicked = viewModel::copyScenario,
        onCancelClicked = dropUnlessResumed(block = onDismiss),
        modifier = modifier,
    )
}
