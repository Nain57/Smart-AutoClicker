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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.mainmenu

import android.content.Context
import android.view.KeyEvent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.MenuDestination
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.Tip
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.brief.DumbScenarioBriefDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.scenario.DumbScenarioDestination

/**
 * The menu displayed once a dumb scenario is started. It allows the user to play the scenario, as well as editing it.
 *
 * The overlay windows are not restored after a process death, holding [onStopClicked] in the destination is safe.
 */
internal class DumbMainMenuDestination(val onStopClicked: () -> Unit) : MenuDestination {
    override val menuPositionKey: String = "DumbMainMenu"
    override val usesLegacyMenuPosition: Boolean = true
}

@Composable
internal fun DumbMainMenuScreen(
    backStack: OverlayBackStack,
    onStopClicked: () -> Unit,
    viewModel: DumbMainMenuModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    OverlayKeyEventHandler { event ->
        event.action == KeyEvent.ACTION_DOWN && event.isStopScenarioKey() && viewModel.stopScenarioPlay()
    }

    DumbMainMenu(
        uiState = uiState ?: DumbMainMenuUiState(isPlaying = false, isPlayButtonEnabled = false),
        onPlayPauseClicked = dropUnlessResumed { onPlayPauseClicked(context, backStack, viewModel) },
        onStopClicked = dropUnlessResumed { onStopClicked() },
        onShowActionsClicked = dropUnlessResumed { showScenarioBrief(backStack, viewModel) },
        onConfigClicked = dropUnlessResumed { showScenarioConfig(backStack, viewModel) },
    )
}

private fun onPlayPauseClicked(context: Context, backStack: OverlayBackStack, viewModel: DumbMainMenuModel) {
    if (viewModel.shouldShowStopVolumeDownTutorialDialog()) {
        context.getTutorialNavigator().pushTip(backStack, Tip.STOP_WITH_VOLUME_DOWN) {
            viewModel.toggleScenarioPlay()
        }
        return
    }

    viewModel.toggleScenarioPlay()
}

private fun showScenarioBrief(backStack: OverlayBackStack, viewModel: DumbMainMenuModel) {
    viewModel.startScenarioEdition {
        backStack.push(DumbScenarioBriefDestination(onConfigSaved = viewModel::saveScenarioChanges))
    }
}

private fun showScenarioConfig(backStack: OverlayBackStack, viewModel: DumbMainMenuModel) {
    viewModel.startScenarioEdition {
        backStack.push(
            DumbScenarioDestination(
                onConfigSaved = viewModel::saveScenarioChanges,
                onConfigDiscarded = viewModel::cancelScenarioChanges,
            )
        )
    }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
internal fun DumbMainMenu(
    uiState: DumbMainMenuUiState,
    onPlayPauseClicked: () -> Unit,
    onStopClicked: () -> Unit,
    onShowActionsClicked: () -> Unit,
    onConfigClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayMenuSurface(modifier = modifier) {
        OverlayMenuButtonColumn {
            OverlayMenuButton(
                painter = rememberAnimatedVectorPainter(
                    animatedImageVector = AnimatedImageVector.animatedVectorResource(R.drawable.anim_play_pause),
                    atEnd = uiState.isPlaying,
                ),
                contentDescription = stringResource(R.string.content_desc_play_pause_scenario),
                onClick = onPlayPauseClicked,
                enabled = uiState.isPlayButtonEnabled,
            )

            // Lookahead aware: the menu window is resized once, to the biggest size, instead of on each frame
            AnimatedVisibility(
                visible = !uiState.isPlaying,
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
                        icon = R.drawable.ic_show_path,
                        contentDescription = stringResource(R.string.content_desc_show_actions),
                        onClick = onShowActionsClicked,
                    )
                    OverlayMenuButton(
                        icon = R.drawable.ds_ic_settings_filled,
                        contentDescription = stringResource(R.string.content_desc_open_action_list),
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
}

@ComponentPreviews
@Composable
private fun DumbMainMenuPreview() {
    val previewWindow = object : OverlayMenuWindow {
        override fun moveBy(dx: Int, dy: Int) = Unit
        override val isPositionLocked: Boolean = false
    }

    KlickrTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalOverlayMenuWindow provides previewWindow) {
            Row {
                DumbMainMenu(
                    uiState = DumbMainMenuUiState(isPlaying = false, isPlayButtonEnabled = true),
                    onPlayPauseClicked = {},
                    onStopClicked = {},
                    onShowActionsClicked = {},
                    onConfigClicked = {},
                )

                Spacer(Modifier.width(10.dp))

                DumbMainMenu(
                    uiState = DumbMainMenuUiState(isPlaying = true, isPlayButtonEnabled = true),
                    onPlayPauseClicked = {},
                    onStopClicked = {},
                    onShowActionsClicked = {},
                    onConfigClicked = {},
                )
            }
        }
    }
}

/** Same as the default LayoutTransition duration, used by the View based menus. */
private const val RESIZE_DURATION_MS = 300
