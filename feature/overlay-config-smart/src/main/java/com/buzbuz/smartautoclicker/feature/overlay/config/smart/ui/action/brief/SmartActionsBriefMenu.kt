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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.brief

import android.content.Context
import android.view.KeyEvent

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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

import com.buzbuz.smartautoclicker.core.base.isStopScenarioKey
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
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDefaultPosition
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredOverlayType
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.monitoring.MonitoredViewType
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.TutorialMonitoredDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.tutorialMonitored
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.ui.composable.brief.ItemBriefScreenOverlay
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.GestureRecorderScreenOverlay
import com.buzbuz.smartautoclicker.core.ui.navigation.MoveToDialogDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.pushActionConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionTypeSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.brief.BriefCardLandscapeSize
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.brief.BriefCardWidthPortrait
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.action.pushActionCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.listKey

/**
 * The actions of the edited event, displayed one at a time over the screen. New click and gesture actions can be
 * recorded directly on the screen. The event edition must be started before pushing it.
 *
 * @param initialFocusedIndex the index of the action displayed when the menu is opened.
 */
internal class SmartActionsBriefDestination(
    val initialFocusedIndex: Int,
) : MenuDestination, TutorialMonitoredDestination {
    override val menuPositionKey: String = "SmartActionsBrief"
    override val defaultMenuPosition: MenuDefaultPosition = MenuDefaultPosition.RightInLandscape
    override val monitoredOverlayType: MonitoredOverlayType = MonitoredOverlayType.SMART_ACTIONS_BRIEF_MENU
}

@Composable
internal fun SmartActionsBriefScreen(
    backStack: OverlayBackStack,
    viewModel: SmartActionsBriefViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var isBriefVisible by rememberSaveable { mutableStateOf(true) }
    val mode = uiState?.mode ?: SmartActionsBriefMode.IDLE

    OverlayKeyEventHandler(enabled = mode == SmartActionsBriefMode.ACTION_TESTING) { event ->
        event.isStopScenarioKey() && event.action == KeyEvent.ACTION_DOWN && viewModel.stopAction()
    }

    SmartActionsBriefMenu(
        mode = mode,
        isBriefVisible = isBriefVisible,
        onBackClicked = dropUnlessResumed {
            if (mode == SmartActionsBriefMode.GESTURE_CAPTURE) viewModel.cancelGestureCapture()
            else backStack.popUpTo(inclusive = true) { it is SmartActionsBriefDestination }
        },
        onRecordClicked = dropUnlessResumed(block = viewModel::startGestureCapture),
        onAddClicked = dropUnlessResumed {
            backStack.pushActionTypeSelection(
                context = context,
                isCopyAvailable = uiState?.isCopyAvailable == true,
                createAction = { type -> viewModel.createNewAction(context, type) },
                startActionEdition = viewModel::startActionEdition,
            )
        },
        onToggleBriefVisibilityClicked = { isBriefVisible = !isBriefVisible },
        onHelpClicked = dropUnlessResumed { context.getTutorialNavigator().pushTip(backStack, Tip.ACTIONS_BRIEF) },
    )

    val state = uiState ?: return
    ItemBriefScreenOverlay(
        itemCount = state.actions.size,
        focusedIndex = state.focusedIndex,
        emptyText = stringResource(R.string.brief_empty_actions),
        itemKey = { index -> state.actions[index].id.listKey },
        onFocusedIndexChanged = viewModel::setFocusedIndex,
        onMoveClicked = viewModel::moveAction,
        onDeleteClicked = viewModel::deleteAction,
        onPlayClicked = { index -> viewModel.playAction(context, index) },
        onIndexClicked = { index ->
            backStack.push(MoveToDialogDestination(index, state.actions.size) { to -> viewModel.moveAction(index, to) })
        },
        visible = isBriefVisible && state.mode != SmartActionsBriefMode.ACTION_TESTING,
        isPanelEnabled = state.mode != SmartActionsBriefMode.GESTURE_CAPTURE,
        isAutoHideEnabled = state.isAutoHideEnabled,
        landscapeItemSize = BriefCardLandscapeSize,
        portraitItemWidth = BriefCardWidthPortrait,
        visualization = {
            state.visualization?.let { visualization ->
                SmartActionBriefCanvas(
                    visualization = visualization,
                    animate = state.mode != SmartActionsBriefMode.GESTURE_CAPTURE,
                    bitmapProvider = viewModel::getConditionBitmap,
                )
            }
        },
        itemContent = { index ->
            SmartActionBriefCard(
                item = state.actions[index],
                onClick = dropUnlessResumed {
                    viewModel.getAction(index)?.let { action ->
                        backStack.pushActionConfig(context, action, viewModel::startActionEdition)
                    }
                },
                modifier =
                    if (index == 0) Modifier.tutorialMonitored(MonitoredViewType.ACTIONS_BRIEF_FIRST_ITEM)
                    else Modifier,
            )
        },
    )

    // Declared after the brief to be displayed over it
    if (state.mode == SmartActionsBriefMode.GESTURE_CAPTURE) {
        GestureRecorderScreenOverlay(
            onGestureChanged = viewModel::updateRecordedGesture,
            onGestureRecorded = { gesture -> viewModel.endGestureCapture(context, gesture) },
            onCancelled = viewModel::cancelGestureCapture,
        )
    }
}

private fun OverlayBackStack.pushActionTypeSelection(
    context: Context,
    isCopyAvailable: Boolean,
    createAction: (ActionType) -> Action,
    startActionEdition: (Action) -> Unit,
) {
    push(
        ActionTypeSelectionDestination(
            onTypeSelected = { type -> pushActionConfig(context, createAction(type), startActionEdition) },
            onCopySelected = { pushActionCopy(context, startActionEdition) }.takeIf { isCopyAvailable },
        )
    )
}

/**
 * The buttons are disabled according to the [mode]: while recording a gesture, only going back, to cancel the
 * recording, is possible. While testing an action, the screen is left to it.
 */
@Composable
internal fun SmartActionsBriefMenu(
    mode: SmartActionsBriefMode,
    isBriefVisible: Boolean,
    onBackClicked: () -> Unit,
    onRecordClicked: () -> Unit,
    onAddClicked: () -> Unit,
    onToggleBriefVisibilityClicked: () -> Unit,
    onHelpClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isIdle = mode == SmartActionsBriefMode.IDLE
    val isTesting = mode == SmartActionsBriefMode.ACTION_TESTING

    OverlayMenuSurface(modifier = modifier) {
        OverlayMenuButtonColumn {
            OverlayMenuButton(
                icon = R.drawable.ds_ic_back,
                contentDescription = stringResource(R.string.content_desc_go_back),
                modifier = Modifier.tutorialMonitored(MonitoredViewType.ACTIONS_BRIEF_MENU_BUTTON_SAVE),
                onClick = onBackClicked,
                enabled = !isTesting,
            )
            OverlayMenuButton(
                icon = R.drawable.ic_gesture_record,
                contentDescription = stringResource(R.string.content_desc_record_gesture),
                onClick = onRecordClicked,
                enabled = isIdle && isBriefVisible,
            )
            OverlayMenuButton(
                icon = R.drawable.ds_ic_add,
                contentDescription = stringResource(R.string.content_desc_add_button),
                modifier = Modifier.tutorialMonitored(MonitoredViewType.ACTIONS_BRIEF_MENU_BUTTON_CREATE_ACTION),
                onClick = onAddClicked,
                enabled = isIdle,
            )
            OverlayMenuButton(
                icon = if (isBriefVisible) R.drawable.ds_ic_visible_on else R.drawable.ds_ic_visible_off,
                contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                onClick = onToggleBriefVisibilityClicked,
                enabled = isIdle,
            )
            OverlayMenuButton(
                icon = R.drawable.ds_ic_help,
                contentDescription = stringResource(R.string.content_desc_help),
                onClick = onHelpClicked,
            )
            OverlayMenuMoveButton(
                icon = R.drawable.ds_ic_move,
                contentDescription = stringResource(R.string.content_desc_move_menu),
                enabled = !isTesting,
            )
        }
    }
}


@ComponentPreviews
@Composable
private fun SmartActionsBriefMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            SmartActionsBriefMenu(
                mode = SmartActionsBriefMode.IDLE,
                isBriefVisible = true,
                onBackClicked = {},
                onRecordClicked = {},
                onAddClicked = {},
                onToggleBriefVisibilityClicked = {},
                onHelpClicked = {},
            )
        }
    }
}
