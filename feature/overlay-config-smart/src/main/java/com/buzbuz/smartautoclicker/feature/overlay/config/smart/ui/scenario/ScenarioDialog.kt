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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.buzbuz.smartautoclicker.core.common.navigation.getDebuggingNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.event.EventCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.config.CountersConfigDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event.EventDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.config.ScenarioConfigPage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.imageevents.ImageEventListPage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.imageevents.ImageEventListViewModel
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more.MorePage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more.MoreViewModel
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more.debugview.DebugViewSettingsDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.triggerevents.TriggerEventListPage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.triggerevents.TriggerEventListViewModel

/**
 * The configuration of the edited scenario. The scenario edition must be started before pushing it.
 *
 * The overlay windows are not restored after a process death, holding the callbacks in the destination is safe.
 *
 * @param onConfigSaved called once the dialog is closed with the save button: the edition must be saved.
 * @param onConfigDiscarded called once the dialog is closed without saving: the edition must be cancelled.
 */
internal class ScenarioDestination(
    val onConfigSaved: () -> Unit,
    val onConfigDiscarded: () -> Unit,
) : DialogDestination, TutorialMonitoredDestination {
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.SCENARIO
}

enum class ScenarioPage(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    IMAGE_EVENTS(R.drawable.ic_screen_event, R.string.menu_item_title_image_events),
    TRIGGER_EVENTS(R.drawable.ic_trigger_event, R.string.menu_item_title_trigger_events),
    CONFIG(R.drawable.ds_ic_settings, R.string.generic_config),
    MORE(R.drawable.ds_ic_more, R.string.menu_item_title_more),
}

@Composable
internal fun ScenarioScreen(
    backStack: OverlayBackStack,
    destination: ScenarioDestination,
    viewModel: ScenarioDialogViewModel = viewModel(),
    moreViewModel: MoreViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedPage by rememberSaveable { mutableStateOf(ScenarioPage.IMAGE_EVENTS) }

    val close: (onClosed: () -> Unit) -> Unit = { onClosed ->
        backStack.popUpTo(inclusive = true) { it === destination }
        onClosed()
    }
    val onDismiss: () -> Unit = {
        if (viewModel.hasUnsavedModifications()) backStack.pushCloseWithoutSavingAlert { close(destination.onConfigDiscarded) }
        else close(destination.onConfigDiscarded)
    }
    val onEventClicked: (Event) -> Unit = { event ->
        viewModel.startEventEdition(event)
        backStack.push(EventDestination)
    }
    val onEventCreationClicked: () -> Unit = {
        if (viewModel.startNewEventEdition(selectedPage)) backStack.push(EventDestination)
    }
    val onEventCopyClicked: (requestTriggerEvents: Boolean) -> Unit = { requestTriggerEvents ->
        backStack.push(
            EventCopyDestination(requestTriggerEvents = requestTriggerEvents) { copiedEvents ->
                // Several copies are only added to the scenario, a single one is opened for edition
                copiedEvents.singleOrNull()?.let(onEventClicked)
            }
        )
    }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(viewModel) {
        viewModel.isEditingScenario.collect { isEditingScenario ->
            if (isEditingScenario) return@collect

            Log.e(TAG, "Closing ScenarioDialog because there is no scenario edited")
            backStack.popUpTo(inclusive = true) { it === destination }
        }
    }

    ScenarioDialog(
        uiState = uiState,
        selectedPage = selectedPage,
        onPageSelected = { selectedPage = it },
        onSaveClicked = dropUnlessResumed {
            moreViewModel.saveConfig()
            close(destination.onConfigSaved)
        },
        onDismissClicked = dropUnlessResumed(block = onDismiss),
        floatingActionButton = { page ->
            when (page) {
                ScenarioPage.IMAGE_EVENTS -> {
                    val imageEventsViewModel: ImageEventListViewModel = viewModel()
                    val imageEventsUiState by imageEventsViewModel.uiState.collectAsStateWithLifecycle()
                    EventsFab(
                        isCopyVisible = imageEventsUiState?.isCopyVisible == true,
                        onCreateClicked = dropUnlessResumed(block = onEventCreationClicked),
                        onCopyClicked = dropUnlessResumed { onEventCopyClicked(false) },
                    )
                }

                ScenarioPage.TRIGGER_EVENTS -> {
                    val triggerEventsViewModel: TriggerEventListViewModel = viewModel()
                    val triggerEventsUiState by triggerEventsViewModel.uiState.collectAsStateWithLifecycle()
                    EventsFab(
                        isCopyVisible = triggerEventsUiState?.isCopyVisible == true,
                        onCreateClicked = dropUnlessResumed(block = onEventCreationClicked),
                        onCopyClicked = dropUnlessResumed { onEventCopyClicked(true) },
                    )
                }

                ScenarioPage.CONFIG,
                ScenarioPage.MORE -> Unit
            }
        },
    ) { page ->
        when (page) {
            ScenarioPage.IMAGE_EVENTS -> ImageEventListPage(onEventClicked = onEventClicked)
            ScenarioPage.TRIGGER_EVENTS -> TriggerEventListPage(onEventClicked = onEventClicked)
            ScenarioPage.CONFIG -> ScenarioConfigPage()
            ScenarioPage.MORE -> MorePage(
                onCountersClicked = { backStack.push(CountersConfigDestination) },
                onDebugViewSettingsClicked = { backStack.push(DebugViewSettingsDestination) },
                onShowDebugReportClicked = { context.getDebuggingNavigator().pushDebugReportDialog(backStack) },
            )
        }
    }
}

@Composable
internal fun ScenarioDialog(
    uiState: ScenarioDialogUiState,
    selectedPage: ScenarioPage,
    onPageSelected: (ScenarioPage) -> Unit,
    onSaveClicked: () -> Unit,
    onDismissClicked: () -> Unit,
    modifier: Modifier = Modifier,
    floatingActionButton: @Composable (ScenarioPage) -> Unit = {},
    content: @Composable (ScenarioPage) -> Unit,
) {
    NavigationDialogScaffold(
        title = stringResource(R.string.dialog_title_scenario_config),
        onDismissClick = onDismissClicked,
        pages = ScenarioPage.entries.map { page ->
            NavigationDialogPage(
                icon = page.icon,
                label = stringResource(page.label),
                hasError = page in uiState.pagesInError,
            )
        },
        selectedPage = selectedPage.ordinal,
        onPageSelected = { index -> onPageSelected(ScenarioPage.entries[index]) },
        modifier = modifier,
        actions = {
            ActionIconButton(
                icon = R.drawable.ds_ic_save_filled,
                contentDescription = null,
                onClick = onSaveClicked,
                modifier = Modifier.tutorialMonitored(MonitoredViewType.SCENARIO_DIALOG_BUTTON_SAVE),
                style = IconButtonStyle.Filled,
                enabled = uiState.canBeSaved,
            )
        },
        pageModifier = { index ->
            if (ScenarioPage.entries[index] == ScenarioPage.TRIGGER_EVENTS)
                Modifier.tutorialMonitored(MonitoredViewType.SCENARIO_DIALOG_TRIGGER_EVENT_TAB)
            else Modifier
        },
        floatingActionButton = { index -> floatingActionButton(ScenarioPage.entries[index]) },
        content = { index -> content(ScenarioPage.entries[index]) },
    )
}

@Composable
private fun EventsFab(
    isCopyVisible: Boolean,
    onCreateClicked: () -> Unit,
    onCopyClicked: () -> Unit,
) {
    FabColumn(
        secondary =
            if (isCopyVisible) {
                {
                    SecondaryFab(
                        icon = R.drawable.ds_ic_copy,
                        contentDescription = stringResource(R.string.content_desc_copy_button),
                        onClick = onCopyClicked,
                    )
                }
            } else null,
    ) {
        PrimaryFab(
            icon = R.drawable.ds_ic_add,
            contentDescription = stringResource(R.string.content_desc_add_button),
            onClick = onCreateClicked,
            modifier = Modifier.tutorialMonitored(MonitoredViewType.SCENARIO_DIALOG_BUTTON_CREATE_EVENT),
        )
    }
}

private const val TAG = "ScenarioDialog"

@ScreenPreviews
@Composable
private fun ScenarioDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ScenarioDialog(
            uiState = ScenarioDialogUiState(pagesInError = setOf(ScenarioPage.CONFIG), canBeSaved = false),
            selectedPage = ScenarioPage.IMAGE_EVENTS,
            onPageSelected = {},
            onSaveClicked = {},
            onDismissClicked = {},
            floatingActionButton = { EventsFab(isCopyVisible = true, onCreateClicked = {}, onCopyClicked = {}) },
        ) {
            Text(text = "Page content")
        }
    }
}
