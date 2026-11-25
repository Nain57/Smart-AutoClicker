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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.FabColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.PrimaryFab
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.DialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.components.fields.TextInputField
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.activities.ActivitySelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.component.ComponentSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.extras.ExtraConfigDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.flags.FlagsSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.intent.IntentActionsSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters.pushThirdPartyApp
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters.pushThirdPartyAppFix
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.TargetDropdownField
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.copyToClipboard
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.getIntentTargetItems
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ListBottomPaddingWithFab

/**
 * The configuration of the edited intent action. The action edition must be started before pushing it, and this
 * dialog ends it: the action is either saved, deleted or discarded once closed.
 */
internal data object IntentDestination : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.INTENT
}

@Composable
internal fun IntentScreen(
    backStack: OverlayBackStack,
    viewModel: IntentViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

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
        viewModel.startExtraEdition(extra)
        backStack.push(ExtraConfigDestination, displayOverCurrent = true)
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingAction.collect { isEditingAction ->
            if (isEditingAction) return@collect

            Log.e(TAG, "Closing IntentDialog because there is no action edited")
            backStack.popUpTo(inclusive = true) { it === IntentDestination }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshThirdPartyApps() }

    IntentDialog(
        uiState = uiState,
        onNameChanged = viewModel::setName,
        onTargetSelected = viewModel::setTarget,
        onSaveClicked = dropUnlessResumed { close(viewModel::saveAction) },
        onDeleteClicked = dropUnlessResumed { close(viewModel::deleteAction) },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        onAddExtraClicked = dropUnlessResumed { pushExtraConfig(viewModel.createNewExtra()) },
    ) { content ->
        when (content) {
            is IntentContentUiState.StartApp -> StartAppIntentContent(
                uiState = content,
                onApplicationClicked = dropUnlessResumed {
                    backStack.push(
                        ActivitySelectionDestination(onApplicationSelected = viewModel::setActivitySelected),
                        displayOverCurrent = true,
                    )
                },
            )

            is IntentContentUiState.Raw -> RawIntentContent(
                uiState = content,
                onSendingTypeSelected = viewModel::setSendingType,
                onIntentActionChanged = viewModel::setIntentAction,
                onIntentActionSearchClicked = dropUnlessResumed {
                    backStack.push(
                        IntentActionsSelectionDestination(
                            currentAction = viewModel.getIntentAction(),
                            onActionSelected = viewModel::setIntentAction,
                        ),
                        displayOverCurrent = true,
                    )
                },
                onFlagsChanged = viewModel::setIntentFlags,
                onFlagsSearchClicked = dropUnlessResumed {
                    backStack.push(
                        FlagsSelectionDestination(
                            currentFlags = viewModel.getIntentFlags(),
                            startActivityFlags = !viewModel.isIntentBroadcast(),
                            onFlagsSelected = viewModel::setIntentFlags,
                        ),
                        displayOverCurrent = true,
                    )
                },
                onComponentNameChanged = viewModel::setComponentName,
                onComponentNameSearchClicked = dropUnlessResumed {
                    backStack.push(
                        ComponentSelectionDestination(onComponentSelected = viewModel::setComponentName),
                        displayOverCurrent = true,
                    )
                },
                onExtraClicked = pushExtraConfig,
            )

            is IntentContentUiState.App -> ThirdPartyAppIntentContent(
                uiState = content,
                onMessageChanged = viewModel::setAppMessage,
                onFixClicked = { status -> backStack.pushThirdPartyAppFix(context, content.app.app, status) },
                onCopyClicked = context::copyToClipboard,
                onOpenAppClicked = { packageName -> backStack.pushThirdPartyApp(context, packageName) },
                onExtraClicked = pushExtraConfig,
            )
        }
    }
}

/**
 * @param uiState the state of the dialog, null while it is loading.
 * @param content the content of the selected target, displayed once loaded.
 */
@Composable
internal fun IntentDialog(
    uiState: IntentUiState?,
    onNameChanged: (String) -> Unit,
    onTargetSelected: (IntentTarget) -> Unit,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    onAddExtraClicked: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (uiState: IntentContentUiState) -> Unit,
) {
    val hasExtras = uiState != null && uiState.content !is IntentContentUiState.StartApp

    DialogScaffold(
        title = stringResource(R.string.dialog_title_intent),
        onDismissClick = onDismissClicked,
        modifier = modifier,
        minHeight = KlickrTheme.dimensions.dialogNavigationMinHeight,
        actions = {
            ActionIconButton(
                icon = R.drawable.ds_ic_delete,
                contentDescription = null,
                onClick = onDeleteClicked,
                enabled = uiState != null,
            )
            ActionIconButton(
                icon = R.drawable.ds_ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                style = IconButtonStyle.Filled,
                enabled = uiState?.canBeSaved == true,
            )
        },
        floatingActionButton = {
            if (hasExtras) {
                FabColumn {
                    PrimaryFab(
                        icon = R.drawable.ds_ic_add,
                        contentDescription = stringResource(R.string.content_desc_add_button),
                        onClick = onAddExtraClicked,
                    )
                }
            }
        },
    ) {
        if (uiState == null) {
            Box(modifier = Modifier.fillMaxWidth().padding(KlickrTheme.spacing.xxl)) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            return@DialogScaffold
        }

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(
                    start = KlickrTheme.spacing.l,
                    end = KlickrTheme.spacing.l,
                    top = KlickrTheme.spacing.xl,
                    bottom = if (hasExtras) ListBottomPaddingWithFab else KlickrTheme.spacing.xl,
                ),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            TextInputField(
                value = uiState.name,
                onValueChange = onNameChanged,
                label = stringResource(R.string.generic_name),
                isError = uiState.nameError,
                inputTransformation = InputTransformation.maxLength(integerResource(R.integer.name_max_length)),
            )

            TargetDropdownField(
                items = uiState.targets,
                selectedValue = uiState.target,
                onValueSelected = onTargetSelected,
                label = stringResource(R.string.dropdown_intent_target_label),
            )

            // The fields can't share their state between two targets using the same content
            key(uiState.target) { content(uiState.content) }
        }
    }
}

private const val TAG = "IntentDialog"

@ScreenPreviews
@Composable
private fun IntentDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        IntentDialog(
            uiState = IntentUiState(
                canBeSaved = false,
                name = "Start application",
                nameError = false,
                target = IntentTarget.START_APP,
                targets = getIntentTargetItems(appsState = emptyMap(), keptTargets = emptySet()),
                content = IntentContentUiState.StartApp(application = null, applicationError = true),
            ),
            onNameChanged = {},
            onTargetSelected = {},
            onSaveClicked = {},
            onDeleteClicked = {},
            onDismissClicked = {},
            onAddExtraClicked = {},
        ) { content ->
            if (content is IntentContentUiState.StartApp) {
                StartAppIntentContent(uiState = content, onApplicationClicked = {})
            }
        }
    }
}
