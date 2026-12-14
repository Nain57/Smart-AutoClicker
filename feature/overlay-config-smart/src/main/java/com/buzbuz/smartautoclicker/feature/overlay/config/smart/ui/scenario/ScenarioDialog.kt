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
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogPage
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dialogs.NavigationDialogScaffold
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.getDebuggingNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.getTutorialNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.confirmation.pushCloseWithoutSavingAlert
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.event.EventCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.eventgroup.EventGroupCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.config.CountersConfigDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event.EventDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.config.EventGroupDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.config.ScenarioConfigPage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.EventsPage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.EventsPageActions
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.move.MoveEventGroupDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more.MorePage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more.MoreViewModel
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more.debugview.DebugViewSettingsDestination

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
    EVENTS(R.drawable.ds_ic_event_group, R.string.menu_item_title_events),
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
    var selectedPage by rememberSaveable { mutableStateOf(ScenarioPage.EVENTS) }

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
    val eventsPageActions = EventsPageActions(
        onEventClicked = onEventClicked,
        onNewEventClicked = { group: EventGroup ->
            viewModel.startNewEventEdition(group)
            backStack.push(EventDestination)
        },
        onEventCopyClicked = { group: EventGroup ->
            backStack.push(
                EventCopyDestination(groupId = group.id) { copiedEvents ->
                    // Several copies are only added to the group, a single one is opened for edition
                    copiedEvents.singleOrNull()?.let(onEventClicked)
                }
            )
        },
        onNewGroupClicked = {
            viewModel.startNewEventGroupEdition()
            backStack.push(EventGroupDestination, displayOverCurrent = true)
        },
        onGroupCopyClicked = {
            backStack.push(EventGroupCopyDestination())
        },
        onGroupConfigClicked = { group: EventGroup ->
            viewModel.startEventGroupEdition(group)
            backStack.push(EventGroupDestination, displayOverCurrent = true)
        },
        onEventsMoveConfirmed = { sourceGroup, eventIds, onEventsMoved ->
            backStack.push(
                MoveEventGroupDestination(
                    sourceGroupId = sourceGroup.id,
                    eventIds = eventIds,
                    onEventsMoved = onEventsMoved,
                ),
                displayOverCurrent = true,
            )
        },
        onGroupsHelpClicked = { context.getTutorialNavigator().pushTip(backStack, Tip.EVENTS_PRIORITY) },
    )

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
    ) { page ->
        when (page) {
            ScenarioPage.EVENTS -> EventsPage(actions = eventsPageActions)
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
        content = { index -> content(ScenarioPage.entries[index]) },
    )
}

private const val TAG = "ScenarioDialog"

@ScreenPreviews
@Composable
private fun ScenarioDialogPreview() {
    KlickrTheme(dynamicColor = false) {
        ScenarioDialog(
            uiState = ScenarioDialogUiState(pagesInError = setOf(ScenarioPage.CONFIG), canBeSaved = false),
            selectedPage = ScenarioPage.EVENTS,
            onPageSelected = {},
            onSaveClicked = {},
            onDismissClicked = {},
        ) {
            Text(text = "Page content")
        }
    }
}
