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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.game.timing

import android.graphics.Point

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconButtonStyle
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.ui.game.TutorialGameCompletedDialog
import com.buzbuz.smartautoclicker.feature.tutorial.ui.game.TutorialGameMenuPlaceholder
import com.buzbuz.smartautoclicker.feature.tutorial.ui.game.TutorialGameTextCard

/**
 * Game of the tutorials with a timing objective: hit the button at a regular frequency, with a scenario running.
 *
 * @param onExit leaves the game, when it is closed or the scenario is stopped.
 */
@Composable
internal fun TimingGameScreen(
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TimingGameViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val shouldExit by viewModel.shouldExit.collectAsStateWithLifecycle()
    val currentOnExit by rememberUpdatedState(onExit)

    LaunchedEffect(shouldExit) {
        if (shouldExit) currentOnExit()
    }

    LifecycleStartEffect(viewModel) {
        viewModel.onScreenStarted()
        onStopOrDispose { viewModel.onScreenStopped() }
    }

    TimingGame(
        uiState = uiState,
        onTimingButtonClicked = viewModel::onTimingButtonHit,
        onResetClicked = viewModel::resetGame,
        onMenuPlaceholderPositioned = viewModel::onMenuPlaceholderPositioned,
        modifier = modifier,
    )

    if ((uiState as? TimingGameUiState.Loaded)?.isCompletionDialogDisplayed == true) {
        TutorialGameCompletedDialog(
            onKeepPlaying = viewModel::dismissCompletionDialog,
            onClose = {
                viewModel.dismissCompletionDialog()
                onExit()
            },
        )
    }
}

@Composable
internal fun TimingGame(
    uiState: TimingGameUiState,
    onTimingButtonClicked: () -> Unit,
    onResetClicked: () -> Unit,
    onMenuPlaceholderPositioned: (Point) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        TimingGameUiState.Loading ->
            Box(modifier = modifier.fillMaxSize()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

        is TimingGameUiState.Loaded ->
            BoxWithConstraints(modifier = modifier.fillMaxSize().padding(KlickrTheme.spacing.l)) {
                val menuPlaceholder = @Composable {
                    TutorialGameMenuPlaceholder(
                        isVisible = uiState.isMenuPlaceholderVisible,
                        onPositioned = onMenuPlaceholderPositioned,
                    )
                }
                val buttons = @Composable { buttonsModifier: Modifier ->
                    Box(modifier = buttonsModifier, contentAlignment = Alignment.Center) {
                        TimingGameButtons(
                            isTimingButtonEnabled = uiState.isTimingButtonEnabled,
                            onTimingButtonClicked = onTimingButtonClicked,
                            onResetClicked = onResetClicked,
                        )
                    }
                }

                if (maxWidth > maxHeight) LandscapeLayout(uiState, menuPlaceholder, buttons)
                else PortraitLayout(uiState, menuPlaceholder, buttons)
            }
    }
}

@Composable
private fun PortraitLayout(
    uiState: TimingGameUiState.Loaded,
    menuPlaceholder: @Composable () -> Unit,
    buttons: @Composable (Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            menuPlaceholder()

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
                    TargetDiffCard(uiState = uiState, modifier = Modifier.weight(1f))
                    TotalDiffCard(uiState = uiState, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
                    ClickCountCard(uiState = uiState, modifier = Modifier.weight(1f))
                    LastDiffCard(uiState = uiState, modifier = Modifier.weight(1f))
                }
            }
        }

        buttons(Modifier.fillMaxWidth().weight(1f))

        TutorialGameTextCard(text = stringResource(uiState.instructionsRes))
    }
}

@Composable
private fun LandscapeLayout(
    uiState: TimingGameUiState.Loaded,
    menuPlaceholder: @Composable () -> Unit,
    buttons: @Composable (Modifier) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
        menuPlaceholder()

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            TutorialGameTextCard(text = stringResource(uiState.instructionsRes))
            buttons(Modifier.fillMaxWidth().weight(1f))
        }

        Column(
            modifier = Modifier.width(LANDSCAPE_SCORES_WIDTH),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            TargetDiffCard(uiState = uiState)
            TotalDiffCard(uiState = uiState)
            ClickCountCard(uiState = uiState)
            LastDiffCard(uiState = uiState)
        }
    }
}

@Composable
private fun TimingGameButtons(
    isTimingButtonEnabled: Boolean,
    onTimingButtonClicked: () -> Unit,
    onResetClicked: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.xl)) {
        ActionIconButton(
            icon = R.drawable.ic_tutorial_timer,
            contentDescription = stringResource(R.string.content_desc_timing_button),
            onClick = onTimingButtonClicked,
            modifier = Modifier.size(GAME_BUTTON_SIZE),
            style = IconButtonStyle.Outlined,
            enabled = isTimingButtonEnabled,
        )
        ActionIconButton(
            icon = R.drawable.ic_tutorial_retry,
            contentDescription = stringResource(R.string.content_desc_reset_timing_game),
            onClick = onResetClicked,
            modifier = Modifier.size(GAME_BUTTON_SIZE),
            style = IconButtonStyle.Filled,
        )
    }
}

@Composable
private fun TargetDiffCard(uiState: TimingGameUiState.Loaded, modifier: Modifier = Modifier) {
    TutorialGameTextCard(
        text = stringResource(R.string.message_target_diff, uiState.targetTotalDiffMs),
        modifier = modifier,
    )
}

@Composable
private fun TotalDiffCard(uiState: TimingGameUiState.Loaded, modifier: Modifier = Modifier) {
    TutorialGameTextCard(
        text = stringResource(R.string.message_total_diff, uiState.cumulativeTimeDiffMs),
        modifier = modifier,
    )
}

@Composable
private fun ClickCountCard(uiState: TimingGameUiState.Loaded, modifier: Modifier = Modifier) {
    TutorialGameTextCard(
        text = stringResource(R.string.message_click_count, uiState.clickCount, uiState.targetClickCount),
        modifier = modifier,
    )
}

@Composable
private fun LastDiffCard(uiState: TimingGameUiState.Loaded, modifier: Modifier = Modifier) {
    TutorialGameTextCard(
        text = stringResource(R.string.message_last_diff, uiState.lastTimeDiffMs),
        modifier = modifier,
    )
}

private val GAME_BUTTON_SIZE = 64.dp
private val LANDSCAPE_SCORES_WIDTH = 175.dp

@ScreenPreviews
@Composable
private fun TimingGamePreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            TimingGame(
                uiState = TimingGameUiState.Loaded(
                    instructionsRes = R.string.message_game_tutorial_timer_reached_conditions,
                    clickCount = 3,
                    targetClickCount = 5,
                    targetTotalDiffMs = 100,
                    cumulativeTimeDiffMs = "+42",
                    lastTimeDiffMs = "-12",
                    isTimingButtonEnabled = true,
                    isMenuPlaceholderVisible = true,
                    isCompletionDialogDisplayed = false,
                ),
                onTimingButtonClicked = {},
                onResetClicked = {},
                onMenuPlaceholderPositioned = {},
            )
        }
    }
}
