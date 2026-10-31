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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.scenario

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.SecondaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogPage
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.dumb.config.R
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.click.DumbClickDestination
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.gesture.DumbGestureDestination
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.pause.DumbPauseDestination
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.scenario.actionlist.DumbActionListPage
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.scenario.actionlist.DumbActionListViewModel
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.scenario.config.DumbScenarioConfigPage

/**
 * The configuration of the edited dumb scenario. The dumb scenario edition must be started before pushing it.
 *
 * The overlay windows are not restored after a process death, holding the callbacks in the destination is safe.
 *
 * @param onConfigSaved called once the dialog is closed with the save button: the edition must be saved.
 * @param onConfigDiscarded called once the dialog is closed without saving: the edition must be cancelled.
 */
internal class DumbScenarioDestination(
    val onConfigSaved: () -> Unit,
    val onConfigDiscarded: () -> Unit,
) : DialogDestination

enum class DumbScenarioPage(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    CONFIG(R.drawable.ic_settings, R.string.menu_item_title_dumb_config),
    ACTIONS(R.drawable.ic_click, R.string.menu_item_title_dumb_actions),
}

@Composable
internal fun DumbScenarioScreen(
    backStack: OverlayBackStack,
    destination: DumbScenarioDestination,
    viewModel: DumbScenarioViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedPage by rememberSaveable { mutableStateOf(DumbScenarioPage.CONFIG) }

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === destination }
        onClosed()
    }
    val onDismiss: () -> Unit = { close(destination.onConfigDiscarded) }

    BackHandler(onBack = onDismiss)

    DumbScenarioDialog(
        uiState = uiState,
        selectedPage = selectedPage,
        onPageSelected = { selectedPage = it },
        onSaveClicked = dropUnlessResumed { close(destination.onConfigSaved) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        floatingActionButton = { page ->
            when (page) {
                DumbScenarioPage.ACTIONS -> {
                    val actionListViewModel: DumbActionListViewModel = viewModel()
                    val actionListUiState by actionListViewModel.uiState.collectAsStateWithLifecycle()
                    DumbActionsFab(
                        isCopyVisible = actionListUiState?.isCopyVisible == true,
                        onCreateClicked = dropUnlessResumed(block = ::showDumbActionCreation),
                        onCopyClicked = dropUnlessResumed(block = ::showDumbActionCopy),
                    )
                }

                DumbScenarioPage.CONFIG -> Unit
            }
        },
    ) { page ->
        when (page) {
            DumbScenarioPage.CONFIG -> DumbScenarioConfigPage()
            DumbScenarioPage.ACTIONS -> {
                val actionListViewModel: DumbActionListViewModel = viewModel()
                DumbActionListPage(
                    onActionClicked = { action -> showDumbActionEdition(backStack, actionListViewModel, action) },
                    viewModel = actionListViewModel,
                )
            }
        }
    }
}

// TODO: The dumb action type selection, as well as the PositionSelectorMenu of the creation flow are not migrated to
//  the Compose overlays yet. Create the action with DumbEditionRepository.dumbActionBuilder, push its configuration
//  (DumbClickDestination for a click, DumbGestureDestination for a gesture, DumbPauseDestination for a pause), and add
//  it with DumbEditionRepository.addNewDumbAction.
private fun showDumbActionCreation() {
    Log.w(TAG, "Dumb action creation is not available yet")
}

// TODO: DumbActionCopyDialog is not migrated to the Compose overlays yet. Push it, create the copy of the selected
//  action with DumbEditionRepository.dumbActionBuilder.createNewDumbActionFrom, then push its configuration and add it
//  with DumbEditionRepository.addNewDumbAction.
private fun showDumbActionCopy() {
    Log.w(TAG, "Dumb action copy is not available yet")
}

private fun showDumbActionEdition(
    backStack: OverlayBackStack,
    viewModel: DumbActionListViewModel,
    action: DumbAction,
) {
    when (action) {
        is DumbAction.DumbClick -> backStack.push(
            DumbClickDestination(
                dumbClick = action,
                onDumbClickSaved = viewModel::updateDumbAction,
                onDumbClickDeleted = viewModel::deleteDumbAction,
                onDumbClickDiscarded = {},
            )
        )

        is DumbAction.DumbPause -> backStack.push(
            DumbPauseDestination(
                dumbPause = action,
                onDumbPauseSaved = viewModel::updateDumbAction,
                onDumbPauseDeleted = viewModel::deleteDumbAction,
                onDumbPauseDiscarded = {},
            )
        )

        is DumbAction.DumbGesture -> backStack.push(
            DumbGestureDestination(
                dumbGesture = action,
                onDumbGestureSaved = viewModel::updateDumbAction,
                onDumbGestureDeleted = viewModel::deleteDumbAction,
                onDumbGestureDiscarded = {},
            )
        )
    }
}

@Composable
internal fun DumbScenarioDialog(
    uiState: DumbScenarioDialogUiState,
    selectedPage: DumbScenarioPage,
    onPageSelected: (DumbScenarioPage) -> Unit,
    onSaveClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    modifier: Modifier = Modifier,
    floatingActionButton: @Composable (DumbScenarioPage) -> Unit = {},
    content: @Composable (DumbScenarioPage) -> Unit,
) {
    NavigationDialogScaffold(
        title = stringResource(R.string.dialog_overlay_title_dumb_scenario_config),
        onDismissClick = onDismissClicked,
        pages = DumbScenarioPage.entries.map { page ->
            NavigationDialogPage(
                icon = page.icon,
                label = stringResource(page.label),
                hasError = page in uiState.pagesInError,
            )
        },
        selectedPage = selectedPage.ordinal,
        onPageSelected = { index -> onPageSelected(DumbScenarioPage.entries[index]) },
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
                enabled = uiState.canBeSaved,
            )
        },
        floatingActionButton = { index -> floatingActionButton(DumbScenarioPage.entries[index]) },
        content = { index -> content(DumbScenarioPage.entries[index]) },
    )
}

@Composable
private fun DumbActionsFab(
    isCopyVisible: Boolean,
    onCreateClicked: () -> Unit,
    onCopyClicked: () -> Unit,
) {
    FabColumn(
        secondary =
            if (isCopyVisible) {
                {
                    SecondaryFab(
                        icon = R.drawable.ic_copy,
                        contentDescription = stringResource(R.string.content_desc_copy_button),
                        onClick = onCopyClicked,
                    )
                }
            } else null,
    ) {
        PrimaryFab(
            icon = R.drawable.ic_add,
            contentDescription = stringResource(R.string.content_desc_add_button),
            onClick = onCreateClicked,
        )
    }
}

private const val TAG = "DumbScenarioDialog"

@ScreenPreviews
@Composable
private fun DumbScenarioDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        DumbScenarioDialog(
            uiState = DumbScenarioDialogUiState(pagesInError = setOf(DumbScenarioPage.ACTIONS), canBeSaved = false),
            selectedPage = DumbScenarioPage.ACTIONS,
            onPageSelected = {},
            onSaveClicked = {},
            onDismissClicked = {},
            floatingActionButton = { DumbActionsFab(isCopyVisible = true, onCreateClicked = {}, onCopyClicked = {}) },
        ) {
            Text(text = "Page content")
        }
    }
}
