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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.action.intent

import android.content.ComponentName
import android.content.res.Configuration
import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogPage
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.dialogs.pushCloseWithoutSavingAlert

/**
 * The configuration of the edited intent action. The action edition must be started before pushing it, and this
 * dialog ends it: the action is either saved, deleted or discarded once closed.
 */
internal data object IntentDestination : DialogDestination

enum class IntentPage(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    SIMPLE(R.drawable.ic_settings, R.string.menu_item_title_simple),
    ADVANCED(R.drawable.ic_settings_advanced, R.string.menu_item_title_advanced),
}

@Composable
internal fun IntentScreen(
    backStack: OverlayBackStack,
    viewModel: IntentViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === IntentDestination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert {
            close(viewModel::discardAction)
        }
        else close(viewModel::discardAction)
    }
    val pushExtraConfig: (IntentExtra<out Any>) -> Unit = { extra ->
        onExtraConfigClicked(extra, viewModel::startExtraEdition)
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingAction.collect { isEditingAction ->
            if (isEditingAction) return@collect

            Log.e(TAG, "Closing IntentDialog because there is no action edited")
            backStack.popUpTo(inclusive = true) { it === IntentDestination }
        }
    }

    IntentDialog(
        uiState = uiState,
        onPageSelected = { page -> viewModel.setIsAdvancedConfiguration(page == IntentPage.ADVANCED) },
        onSaveClicked = dropUnlessResumed { close(viewModel::saveAction) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteAction) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onAddExtraClicked = dropUnlessResumed { pushExtraConfig(viewModel.createNewExtra()) },
    ) { page, state ->
        when (page) {
            IntentPage.SIMPLE -> SimpleIntentContent(
                uiState = state,
                onNameChanged = viewModel::setName,
                onApplicationClicked = dropUnlessResumed { onActivitySelectionClicked(viewModel::setActivitySelected) },
            )

            IntentPage.ADVANCED -> AdvancedIntentContent(
                uiState = state,
                onNameChanged = viewModel::setName,
                onSendingTypeSelected = viewModel::setSendingType,
                onIntentActionChanged = viewModel::setIntentAction,
                onIntentActionSearchClicked = dropUnlessResumed {
                    onIntentActionSelectionClicked(viewModel.getIntentAction(), viewModel::setIntentAction)
                },
                onFlagsChanged = viewModel::setIntentFlags,
                onFlagsSearchClicked = dropUnlessResumed {
                    onFlagsSelectionClicked(
                        currentFlags = viewModel.getIntentFlags(),
                        startActivityFlags = !viewModel.isIntentBroadcast(),
                        onFlagsSelected = viewModel::setIntentFlags,
                    )
                },
                onComponentNameChanged = viewModel::setComponentName,
                onComponentNameSearchClicked = dropUnlessResumed {
                    onComponentSelectionClicked(viewModel::setComponentName)
                },
                onExtraClicked = pushExtraConfig,
            )
        }
    }
}

// TODO: ActivitySelectionDialog not migrated to the Compose overlays yet. Push it displayed over this dialog, and set
//  the selected activity with onActivitySelected.
private fun onActivitySelectionClicked(onActivitySelected: (ComponentName) -> Unit) {
    Log.w(TAG, "Activity selection is not available yet $onActivitySelected")
}

// TODO: IntentActionsSelectionDialog not migrated to the Compose overlays yet. Push it with
//  forBroadcastReception = false and the current intent action, and set the selected one with onActionSelected.
private fun onIntentActionSelectionClicked(currentAction: String?, onActionSelected: (String) -> Unit) {
    Log.w(TAG, "Intent action selection is not available yet $currentAction $onActionSelected")
}

// TODO: FlagsSelectionDialog not migrated to the Compose overlays yet. Push it with the current flags and
//  startActivityFlags, and set the selected ones with onFlagsSelected.
private fun onFlagsSelectionClicked(currentFlags: Int, startActivityFlags: Boolean, onFlagsSelected: (Int?) -> Unit) {
    Log.w(TAG, "Flags selection is not available yet $currentFlags $startActivityFlags $onFlagsSelected")
}

// TODO: ComponentSelectionDialog not migrated to the Compose overlays yet. Push it, and set the selected component
//  name with onComponentSelected.
private fun onComponentSelectionClicked(onComponentSelected: (ComponentName?) -> Unit) {
    Log.w(TAG, "Component selection is not available yet $onComponentSelected")
}

// TODO: ExtraConfigDialog not migrated to the Compose overlays yet. Start the edition of the extra with startEdition,
//  then push it displayed over this dialog: it upserts, deletes or dismisses the edited extra.
private fun onExtraConfigClicked(extra: IntentExtra<out Any>, startEdition: (IntentExtra<out Any>) -> Unit) {
    Log.w(TAG, "Extra configuration is not available yet for ${extra.id} $startEdition")
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param content the content of the selected page, displayed once loaded.
 */
@Composable
internal fun IntentDialog(
    uiState: IntentUiState?,
    onPageSelected: (IntentPage) -> Unit,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onAddExtraClicked: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (page: IntentPage, uiState: IntentUiState) -> Unit,
) {
    val selectedPage = if (uiState?.isAdvanced == true) IntentPage.ADVANCED else IntentPage.SIMPLE

    NavigationDialogScaffold(
        title = stringResource(R.string.dialog_title_intent),
        onDismissClick = onDismissClicked,
        pages = IntentPage.entries.map { page ->
            NavigationDialogPage(icon = page.icon, label = stringResource(page.label))
        },
        selectedPage = selectedPage.ordinal,
        onPageSelected = { index -> onPageSelected(IntentPage.entries[index]) },
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ic_delete,
                contentDescription = null,
                onClick = onDeleteClicked,
                enabled = uiState != null,
            )
            ActionIconButton(
                icon = R.drawable.ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
                enabled = uiState?.canBeSaved == true,
            )
        },
        floatingActionButton = { index ->
            if (uiState != null && IntentPage.entries[index] == IntentPage.ADVANCED) {
                FabColumn {
                    PrimaryFab(
                        icon = R.drawable.ic_add,
                        contentDescription = stringResource(R.string.content_desc_add_button),
                        onClick = onAddExtraClicked,
                    )
                }
            }
        },
    ) { index ->
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@NavigationDialogScaffold
        }

        content(IntentPage.entries[index], uiState)
    }
}

private const val TAG = "IntentDialog"

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun IntentDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        IntentDialog(
            uiState = previewIntentUiState,
            onPageSelected = {},
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onAddExtraClicked = {},
        ) { _, uiState ->
            SimpleIntentContent(uiState = uiState, onNameChanged = {}, onApplicationClicked = {})
        }
    }
}
