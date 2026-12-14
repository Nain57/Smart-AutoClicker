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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.brief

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
import com.buzbuz.smartautoclicker.core.common.overlays.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayKeyEventHandler
import com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayMenuMoveButton
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDefaultPosition
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.ui.composable.brief.ItemBriefScreenOverlay
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.GestureRecorderScreenOverlay
import com.buzbuz.smartautoclicker.core.ui.navigation.MoveToDialogDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.listKey
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.pushDumbActionCreation
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.pushDumbActionEdition

/**
 * The actions of the edited dumb scenario, displayed one at a time over the screen. New clicks and gestures can be
 * recorded directly on the screen. The dumb scenario edition must be started before pushing it.
 *
 * The overlay windows are not restored after a process death, holding [onConfigSaved] in the destination is safe.
 *
 * @param onConfigSaved called once the menu is closed: the edition must be saved.
 */
internal class DumbScenarioBriefDestination(val onConfigSaved: () -> Unit) : MenuDestination {
    override val menuPositionKey: String = "DumbScenarioBrief"
    override val defaultMenuPosition: MenuDefaultPosition = MenuDefaultPosition.RightInLandscape
}

@Composable
internal fun DumbScenarioBriefScreen(
    backStack: OverlayBackStack,
    destination: DumbScenarioBriefDestination,
    viewModel: DumbScenarioBriefViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var isBriefVisible by rememberSaveable { mutableStateOf(true) }
    val mode = uiState?.mode ?: DumbScenarioBriefMode.IDLE

    OverlayKeyEventHandler(enabled = mode == DumbScenarioBriefMode.ACTION_TESTING) { event ->
        event.isStopScenarioKey() && event.action == KeyEvent.ACTION_DOWN && viewModel.stopAction()
    }

    DumbScenarioBriefMenu(
        mode = mode,
        isBriefVisible = isBriefVisible,
        onBackClicked = dropUnlessResumed {
            when (mode) {
                DumbScenarioBriefMode.GESTURE_CAPTURE -> viewModel.cancelGestureCapture()
                DumbScenarioBriefMode.ACTION_TESTING -> viewModel.stopAction()
                DumbScenarioBriefMode.IDLE -> {
                    backStack.popUpTo(inclusive = true) { it === destination }
                    destination.onConfigSaved()
                }
            }
        },
        onRecordClicked = dropUnlessResumed(block = viewModel::startGestureCapture),
        onAddClicked = dropUnlessResumed {
            backStack.pushDumbActionCreation(
                isCopyAvailable = uiState?.isCopyAvailable == true,
                createAction = { type -> viewModel.createNewDumbAction(context, type) },
                onCreationSaved = viewModel::addNewDumbAction,
            )
        },
        onToggleBriefVisibilityClicked = { isBriefVisible = !isBriefVisible },
    )

    val state = uiState ?: return
    ItemBriefScreenOverlay(
        itemCount = state.actions.size,
        focusedIndex = state.focusedIndex,
        emptyText = stringResource(R.string.message_dumb_brief_empty_action_list),
        itemKey = { index -> state.actions[index].action.id.listKey },
        onFocusedIndexChanged = viewModel::setFocusedIndex,
        onMoveClicked = viewModel::moveAction,
        onDeleteClicked = viewModel::deleteAction,
        onPlayClicked = viewModel::playAction,
        onIndexClicked = { index ->
            backStack.push(MoveToDialogDestination(index, state.actions.size) { to -> viewModel.moveAction(index, to) })
        },
        visible = isBriefVisible && state.mode != DumbScenarioBriefMode.ACTION_TESTING,
        isPanelEnabled = state.mode != DumbScenarioBriefMode.GESTURE_CAPTURE,
        landscapeItemSize = DumbBriefCardLandscapeSize,
        portraitItemWidth = BriefCardWidthPortrait,
        visualization = {
            state.visualization?.let { visualization ->
                DumbActionBriefCanvas(
                    visualization = visualization,
                    animate = state.mode != DumbScenarioBriefMode.GESTURE_CAPTURE,
                )
            }
        },
        itemContent = { index ->
            DumbActionBriefCard(
                details = state.actions[index],
                onClick = dropUnlessResumed {
                    viewModel.getAction(index)?.let { action ->
                        backStack.pushDumbActionEdition(
                            action = action,
                            onSaved = viewModel::updateDumbAction,
                            onDeleted = viewModel::deleteDumbAction,
                        )
                    }
                },
            )
        },
    )

    // Declared after the brief to be displayed over it
    if (state.mode == DumbScenarioBriefMode.GESTURE_CAPTURE) {
        GestureRecorderScreenOverlay(
            onGestureChanged = viewModel::updateRecordedGesture,
            onGestureRecorded = { gesture -> viewModel.endGestureCapture(context, gesture) },
            onCancelled = viewModel::cancelGestureCapture,
        )
    }
}

/**
 * The buttons are disabled according to the [mode]: while recording a gesture, only going back, to cancel the
 * recording, is possible. While testing an action, going back stops it.
 */
@Composable
internal fun DumbScenarioBriefMenu(
    mode: DumbScenarioBriefMode,
    isBriefVisible: Boolean,
    onBackClicked: () -> Unit,
    onRecordClicked: () -> Unit,
    onAddClicked: () -> Unit,
    onToggleBriefVisibilityClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isIdle = mode == DumbScenarioBriefMode.IDLE

    OverlayMenuSurface(modifier = modifier) {
        OverlayMenuButtonColumn {
            OverlayMenuButton(
                icon = R.drawable.ds_ic_back,
                contentDescription = stringResource(R.string.content_desc_go_back),
                onClick = onBackClicked,
            )
            OverlayMenuButton(
                icon = R.drawable.ic_gesture_record,
                contentDescription = stringResource(R.string.content_desc_record_gesture),
                onClick = onRecordClicked,
                enabled = isIdle && isBriefVisible,
            )
            OverlayMenuButton(
                icon = R.drawable.ds_ic_add,
                contentDescription = stringResource(R.string.content_desc_add_action),
                onClick = onAddClicked,
                enabled = isIdle,
            )
            OverlayMenuButton(
                icon = if (isBriefVisible) R.drawable.ds_ic_visible_on else R.drawable.ds_ic_visible_off,
                contentDescription = stringResource(R.string.content_desc_toggle_overlay_visibility),
                onClick = onToggleBriefVisibilityClicked,
                enabled = isIdle,
            )
            OverlayMenuMoveButton(
                icon = R.drawable.ds_ic_move,
                contentDescription = stringResource(R.string.content_desc_move_menu),
                enabled = mode != DumbScenarioBriefMode.ACTION_TESTING,
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun DumbScenarioBriefMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            DumbScenarioBriefMenu(
                mode = DumbScenarioBriefMode.IDLE,
                isBriefVisible = true,
                onBackClicked = {},
                onRecordClicked = {},
                onAddClicked = {},
                onToggleBriefVisibilityClicked = {},
            )
        }
    }
}
