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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu

import android.content.Context
import android.view.KeyEvent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.base.isStopScenarioKey
import com.buzbuz.smartautoclicker.core.common.designsystem.components.badges.ErrorBadge
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButtonColumn
import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuSurface
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.getTutorialNavigator
import com.buzbuz.smartautoclicker.core.common.overlays.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayKeyEventHandler
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogButton
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters.pushAlphabetSheet
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.starters.pushRestartMediaProjection
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.text.alphabet.AlphabetSheet
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.debugging.LiveDebuggingActionsItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.debugging.LiveDebuggingDisplayConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.debugging.LiveDebuggingPanel
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.debugging.LiveDebuggingUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ScenarioDestination

import kotlinx.coroutines.launch

/**
 * The menu displayed once a smart scenario is started. It allows the user to start the detection on the scenario, as
 * well as editing it.
 *
 * The overlay windows are not restored after a process death, holding [onStopClicked] in the destination is safe.
 */
internal class MainMenuDestination(val onStopClicked: () -> Unit) : MenuDestination, TutorialMonitoredDestination {
    override val menuPositionKey: String = "SmartMainMenu"
    override val usesLegacyMenuPosition: Boolean = true
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.MAIN_MENU
}

@Composable
internal fun MainMenuScreen(
    backStack: OverlayBackStack,
    onStopClicked: () -> Unit,
    viewModel: MainMenuModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        // Loaded before the paywall is requested, to reduce the user waiting time
        viewModel.loadAdIfNeeded(context)
        onStopOrDispose { }
    }

    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                viewModel.nativeLibError.collect { haveError ->
                    if (haveError) backStack.pushStopScenarioAlert(R.string.error_dialog_message_error_native_lib, onStopClicked)
                }
            }
            launch {
                viewModel.screenCaptureError.collect { haveError ->
                    if (haveError) backStack.pushStopScenarioAlert(R.string.error_dialog_message_screen_capture_unsupported, onStopClicked)
                }
            }
        }
    }

    OverlayKeyEventHandler { event ->
        event.action == KeyEvent.ACTION_DOWN && event.isStopScenarioKey() && viewModel.stopDetection()
    }

    MainMenu(
        uiState = uiState ?: MainMenuUiState(
            isDetecting = false,
            isPlayButtonEnabled = false,
            isProjectionErrorVisible = false,
            isDebugPanelVisible = false,
        ),
        onPlayPauseClicked = dropUnlessResumed { onPlayPauseClicked(context, backStack, viewModel) },
        onStopClicked = dropUnlessResumed { onStopClicked() },
        onConfigClicked = dropUnlessResumed { onConfigClicked(context, backStack, viewModel) },
    )
}

private fun onPlayPauseClicked(context: Context, backStack: OverlayBackStack, viewModel: MainMenuModel) {
    when {
        viewModel.shouldDownloadModels() ->
            backStack.pushAlphabetSheet(context, AlphabetSheet.REQUIRED)

        viewModel.shouldRestartMediaProjection() -> backStack.pushRestartMediaProjection(context)

        viewModel.shouldShowStopVolumeDownTutorialDialog() ->
            context.getTutorialNavigator().pushTip(backStack, Tip.STOP_WITH_VOLUME_DOWN) {
                viewModel.toggleDetection(context)
            }

        else -> viewModel.toggleDetection(context)
    }
}

private fun onConfigClicked(context: Context, backStack: OverlayBackStack, viewModel: MainMenuModel) {
    if (viewModel.shouldRestartMediaProjection()) {
        backStack.pushRestartMediaProjection(context)
        return
    }

    viewModel.startScenarioEdition { backStack.pushScenarioConfig(viewModel) }
}

private fun OverlayBackStack.pushScenarioConfig(viewModel: MainMenuModel) {
    push(
        ScenarioDestination(
            onConfigSaved = {
                viewModel.saveScenarioChanges { success -> if (!success) pushScenarioSaveErrorAlert(viewModel) }
            },
            onConfigDiscarded = viewModel::cancelScenarioChanges,
        )
    )
}

private fun OverlayBackStack.pushScenarioSaveErrorAlert(viewModel: MainMenuModel) {
    push(
        AlertDialogDestination(
            title = R.string.dialog_overlay_title_warning,
            message = R.string.error_dialog_message_scenario_saving,
            confirmButton = AlertDialogButton(R.string.generic_modify) { pushScenarioConfig(viewModel) },
            dismissButton = AlertDialogButton(android.R.string.cancel, viewModel::cancelScenarioChanges),
        )
    )
}

private fun OverlayBackStack.pushStopScenarioAlert(message: Int, onStopClicked: () -> Unit) {
    push(
        AlertDialogDestination(
            title = R.string.dialog_overlay_title_warning,
            message = message,
            confirmButton = AlertDialogButton(android.R.string.ok, onStopClicked),
            // The detection can't work, nothing else can be done
            onBack = onStopClicked,
        )
    )
}

@Composable
internal fun MainMenu(
    uiState: MainMenuUiState,
    onPlayPauseClicked: () -> Unit,
    onStopClicked: () -> Unit,
    onConfigClicked: () -> Unit,
    modifier: Modifier = Modifier,
    debugPanel: @Composable () -> Unit = { LiveDebuggingPanel() },
) {
    OverlayMenuSurface(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MenuButtons(
                uiState = uiState,
                onPlayPauseClicked = onPlayPauseClicked,
                onStopClicked = onStopClicked,
                onConfigClicked = onConfigClicked,
            )

            // Changed in the same transition than the buttons: the window is resized only once for both
            AnimatedVisibility(
                visible = uiState.isDebugPanelVisible,
                enter = expandHorizontally(tween(RESIZE_DURATION_MS)) + fadeIn(tween(RESIZE_DURATION_MS)),
                exit = shrinkHorizontally(tween(RESIZE_DURATION_MS)) + fadeOut(tween(RESIZE_DURATION_MS)),
            ) {
                debugPanel()
            }
        }
    }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
private fun MenuButtons(
    uiState: MainMenuUiState,
    onPlayPauseClicked: () -> Unit,
    onStopClicked: () -> Unit,
    onConfigClicked: () -> Unit,
) {
    OverlayMenuButtonColumn {
        Box {
            OverlayMenuButton(
                painter = rememberAnimatedVectorPainter(
                    animatedImageVector = AnimatedImageVector.animatedVectorResource(R.drawable.anim_play_pause),
                    atEnd = uiState.isDetecting,
                ),
                contentDescription = stringResource(R.string.content_desc_play_pause_scenario),
                modifier = Modifier.tutorialMonitored(MonitoredViewType.MAIN_MENU_BUTTON_PLAY),
                onClick = onPlayPauseClicked,
                enabled = uiState.isPlayButtonEnabled,
            )

            if (uiState.isProjectionErrorVisible) {
                ErrorBadge(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(KlickrTheme.spacing.xs),
                )
            }
        }

        // Lookahead aware: the menu window is resized once, to the biggest size, instead of on each frame
        AnimatedVisibility(
            visible = !uiState.isDetecting,
            enter = expandVertically(tween(RESIZE_DURATION_MS)) + fadeIn(tween(RESIZE_DURATION_MS)),
            exit = shrinkVertically(tween(RESIZE_DURATION_MS)) + fadeOut(tween(RESIZE_DURATION_MS)),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OverlayMenuButton(
                    icon = R.drawable.ic_stop,
                    contentDescription = stringResource(R.string.content_desc_stop_clicker),
                    onClick = onStopClicked,
                )
                OverlayMenuButton(
                    icon = R.drawable.ds_ic_settings_filled,
                    contentDescription = stringResource(R.string.content_desc_open_event_list),
                    modifier = Modifier.tutorialMonitored(MonitoredViewType.MAIN_MENU_BUTTON_CONFIG),
                    onClick = onConfigClicked,
                )
            }
        }

        OverlayMenuMoveButton(
            icon = R.drawable.ds_ic_move,
            contentDescription = stringResource(R.string.content_desc_move_menu),
        )
    }
}

@ComponentPreviews
@Composable
private fun MainMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            Column {
                Row {
                    MainMenu(
                        uiState = MainMenuUiState(
                            isDetecting = false,
                            isPlayButtonEnabled = true,
                            isProjectionErrorVisible = true,
                            isDebugPanelVisible = false,
                        ),
                        onPlayPauseClicked = {},
                        onStopClicked = {},
                        onConfigClicked = {},
                    )

                    Spacer(Modifier.width(10.dp))

                    MainMenu(
                        uiState = MainMenuUiState(
                            isDetecting = true,
                            isPlayButtonEnabled = true,
                            isProjectionErrorVisible = false,
                            isDebugPanelVisible = false,
                        ),
                        onPlayPauseClicked = {},
                        onStopClicked = {},
                        onConfigClicked = {},
                    )
                }

                Spacer(Modifier.height(10.dp))

                MainMenu(
                    uiState = MainMenuUiState(
                        isDetecting = true,
                        isPlayButtonEnabled = true,
                        isProjectionErrorVisible = false,
                        isDebugPanelVisible = true,
                    ),
                    onPlayPauseClicked = {},
                    onStopClicked = {},
                    onConfigClicked = {},
                    debugPanel = {
                        LiveDebuggingPanel(
                            lastPositive = LiveDebuggingUiState(
                                eventIcon = R.drawable.ic_condition,
                                eventName = "Collect the daily reward",
                                eventFulfilledCount = "42",
                                eventDuration = "87ms",
                                actions = listOf(
                                    LiveDebuggingActionsItem(R.drawable.ic_action_click),
                                    LiveDebuggingActionsItem(R.drawable.ic_action_pause),
                                ),
                            ),
                            heldEvent = "Hold the jump button - 3s",
                            displayConfig = LiveDebuggingDisplayConfig(
                                showEventStats = true,
                                showActions = true,
                                showHeldFinger = true,
                            ),
                            modifier = Modifier.background(KlickrTheme.overlay.menuBackground),
                        )
                    }
                )
            }
        }
    }
}

/** Same as the default LayoutTransition duration, used by the View based menus. */
private const val RESIZE_DURATION_MS = 300

