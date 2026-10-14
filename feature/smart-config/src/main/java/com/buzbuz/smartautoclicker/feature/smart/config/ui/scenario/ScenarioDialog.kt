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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario

import android.content.res.Configuration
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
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
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.AlertDialogButton
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.AlertDialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.ui.counter.config.CountersConfigDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.config.ScenarioConfigPage
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.imageevents.ImageEventListPage
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.imageevents.ImageEventListViewModel
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.more.MorePage
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.more.MoreViewModel
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.triggerevents.TriggerEventListPage
import com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.triggerevents.TriggerEventListViewModel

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
) : DialogDestination

enum class ScenarioPage(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    IMAGE_EVENTS(R.drawable.ic_screen_event, R.string.menu_item_title_image_events),
    TRIGGER_EVENTS(R.drawable.ic_trigger_event, R.string.menu_item_title_trigger_events),
    CONFIG(R.drawable.ic_settings, R.string.generic_config),
    MORE(R.drawable.ic_more, R.string.menu_item_title_more),
}

@Composable
internal fun ScenarioScreen(
    backStack: OverlayBackStack,
    destination: ScenarioDestination,
    viewModel: ScenarioDialogViewModel = viewModel(),
    moreViewModel: MoreViewModel = viewModel(),
) {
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
                        onCreateClicked = dropUnlessResumed(block = ::onEventCreationClicked),
                        onCopyClicked = dropUnlessResumed(block = ::onEventCopyClicked),
                    )
                }

                ScenarioPage.TRIGGER_EVENTS -> {
                    val triggerEventsViewModel: TriggerEventListViewModel = viewModel()
                    val triggerEventsUiState by triggerEventsViewModel.uiState.collectAsStateWithLifecycle()
                    EventsFab(
                        isCopyVisible = triggerEventsUiState?.isCopyVisible == true,
                        onCreateClicked = dropUnlessResumed(block = ::onEventCreationClicked),
                        onCopyClicked = dropUnlessResumed(block = ::onEventCopyClicked),
                    )
                }

                ScenarioPage.CONFIG,
                ScenarioPage.MORE -> Unit
            }
        },
    ) { page ->
        when (page) {
            ScenarioPage.IMAGE_EVENTS -> ImageEventListPage(onEventClicked = ::onEventClicked)
            ScenarioPage.TRIGGER_EVENTS -> TriggerEventListPage(onEventClicked = ::onEventClicked)
            ScenarioPage.CONFIG -> ScenarioConfigPage()
            ScenarioPage.MORE -> MorePage(onCountersClicked = { backStack.push(CountersConfigDestination) })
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
                icon = R.drawable.ic_save_filled,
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
            modifier = Modifier.tutorialMonitored(MonitoredViewType.SCENARIO_DIALOG_BUTTON_CREATE_EVENT),
        )
    }
}

private fun OverlayBackStack.pushCloseWithoutSavingAlert(onConfirmed: () -> Unit) {
    push(
        AlertDialogDestination(
            title = R.string.dialog_overlay_title_warning,
            message = R.string.warning_dialog_message_close_without_saving,
            confirmButton = AlertDialogButton(android.R.string.ok, onConfirmed),
            dismissButton = AlertDialogButton(android.R.string.cancel),
        )
    )
}

// TODO: EventDialog not migrated to the Compose overlays yet. The event edition must only be started with it, or it
//  would never be stopped.
private fun onEventClicked(event: Event) {
    Log.w(TAG, "Event configuration is not available yet for ${event.id}")
}

// TODO: EventDialog not migrated to the Compose overlays yet, see onEventClicked.
private fun onEventCreationClicked() {
    Log.w(TAG, "Event creation is not available yet")
}

// TODO: EventCopyDialog not migrated to the Compose overlays yet.
private fun onEventCopyClicked() {
    Log.w(TAG, "Event copy is not available yet")
}

private const val TAG = "ScenarioDialog"

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Landscape", widthDp = 720, heightDp = 360)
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
