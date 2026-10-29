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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.game.clickcount

import android.graphics.Point

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.IconTextButton
import com.buzbuz.smartautoclicker.core.common.designsystem.components.cards.ContentCard
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.subject.quickclickgame.QuickClickGameTargetType
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.ui.game.TutorialGameCompletedDialog
import com.buzbuz.smartautoclicker.core.ui.R as UiR

import kotlin.math.roundToInt

/**
 * Game of the tutorials with a click count objective: hit the targets as many times as possible before the end of
 * the timer, with a scenario running.
 *
 * @param onExit leaves the game, when it is closed or the scenario is stopped.
 */
@Composable
internal fun ClickCountGameScreen(
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClickCountGameViewModel = hiltViewModel(),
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

    ClickCountGame(
        uiState = uiState,
        onStartClicked = viewModel::startGame,
        onTargetClicked = viewModel::onTargetHit,
        onMenuPlaceholderPositioned = viewModel::onMenuPlaceholderPositioned,
        modifier = modifier,
    )

    if ((uiState as? ClickCountGameUiState.Loaded)?.isCompletionDialogDisplayed == true) {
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
internal fun ClickCountGame(
    uiState: ClickCountGameUiState,
    onStartClicked: () -> Unit,
    onTargetClicked: (QuickClickGameTargetType) -> Unit,
    onMenuPlaceholderPositioned: (Point) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        ClickCountGameUiState.Loading ->
            Box(modifier = modifier.fillMaxSize()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

        is ClickCountGameUiState.Loaded ->
            BoxWithConstraints(modifier = modifier.fillMaxSize().padding(KlickrTheme.spacing.l)) {
                val menuPlaceholder = @Composable {
                    MenuPlaceholder(
                        isVisible = uiState.isMenuPlaceholderVisible,
                        onPositioned = onMenuPlaceholderPositioned,
                    )
                }
                val gameArea = @Composable { areaModifier: Modifier ->
                    ClickCountGameArea(
                        targets = uiState.targets,
                        onTargetClicked = onTargetClicked,
                        modifier = areaModifier,
                    ) {
                        if (!uiState.isGameStarted) {
                            IconTextButton(
                                icon = UiR.drawable.ic_play_arrow,
                                text = stringResource(R.string.button_text_tutorial_start_game),
                                onClick = onStartClicked,
                            )
                        }
                    }
                }

                if (maxWidth > maxHeight) LandscapeLayout(uiState, menuPlaceholder, gameArea)
                else PortraitLayout(uiState, menuPlaceholder, gameArea)
            }
    }
}

@Composable
private fun PortraitLayout(
    uiState: ClickCountGameUiState.Loaded,
    menuPlaceholder: @Composable () -> Unit,
    gameArea: @Composable (Modifier) -> Unit,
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
                GameTextCard(text = stringResource(uiState.instructionsRes))
                Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
                    ScoreCards(uiState = uiState, modifier = Modifier.weight(1f))
                }
            }
        }

        gameArea(Modifier.fillMaxWidth().weight(1f))

        TimeLeftCard(timeLeft = uiState.timeLeft, isBlinking = uiState.isGameStarted)
    }
}

@Composable
private fun LandscapeLayout(
    uiState: ClickCountGameUiState.Loaded,
    menuPlaceholder: @Composable () -> Unit,
    gameArea: @Composable (Modifier) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l)) {
        menuPlaceholder()

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
        ) {
            GameTextCard(text = stringResource(uiState.instructionsRes))

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
            ) {
                gameArea(Modifier.weight(1f).fillMaxSize())

                Column(
                    modifier = Modifier.width(LANDSCAPE_SCORES_WIDTH),
                    verticalArrangement = Arrangement.spacedBy(KlickrTheme.spacing.l),
                ) {
                    ScoreCards(uiState = uiState)
                    Spacer(modifier = Modifier.weight(1f))
                    TimeLeftCard(timeLeft = uiState.timeLeft, isBlinking = uiState.isGameStarted)
                }
            }
        }
    }
}

/** Space for the floating menu, locked on top of it during the game. */
@Composable
private fun MenuPlaceholder(
    isVisible: Boolean,
    onPositioned: (Point) -> Unit,
) {
    val density = LocalDensity.current
    val offsetX = with(density) { KlickrTheme.spacing.l.roundToPx() }
    val offsetY = with(density) { KlickrTheme.spacing.m.roundToPx() }

    OutlinedCard(
        modifier = Modifier
            .size(width = MENU_PLACEHOLDER_WIDTH, height = MENU_PLACEHOLDER_HEIGHT)
            .alpha(if (isVisible) 1f else 0f)
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInWindow()
                onPositioned(Point(position.x.roundToInt() + offsetX, position.y.roundToInt() + offsetY))
            },
    ) {}
}

@Composable
private fun ScoreCards(
    uiState: ClickCountGameUiState.Loaded,
    modifier: Modifier = Modifier,
) {
    GameTextCard(text = stringResource(R.string.message_score, uiState.score), modifier = modifier)
    GameTextCard(text = stringResource(R.string.message_high_score, uiState.highScore), modifier = modifier)
}

@Composable
private fun TimeLeftCard(timeLeft: Long, isBlinking: Boolean) {
    val textAlpha = if (isBlinking) {
        val transition = rememberInfiniteTransition(label = "timeLeftBlink")
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.5f,
            animationSpec = infiniteRepeatable(tween(TIME_LEFT_BLINK_DURATION_MS), RepeatMode.Reverse),
            label = "timeLeftAlpha",
        )
        alpha
    } else 1f

    GameTextCard(
        text = stringResource(R.string.message_time_left, timeLeft),
        textModifier = Modifier.graphicsLayer { alpha = textAlpha },
    )
}

@Composable
private fun GameTextCard(
    text: String,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
) {
    ContentCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = text,
            modifier = textModifier.fillMaxWidth().padding(vertical = KlickrTheme.spacing.s),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

private val MENU_PLACEHOLDER_WIDTH = 56.dp
private val MENU_PLACEHOLDER_HEIGHT = 152.dp
private val LANDSCAPE_SCORES_WIDTH = 175.dp
private const val TIME_LEFT_BLINK_DURATION_MS = 250

@ScreenPreviews
@Composable
private fun ClickCountGamePreview() {
    KlickrTheme(dynamicColor = false) {
        Surface {
            ClickCountGame(
                uiState = ClickCountGameUiState.Loaded(
                    instructionsRes = R.string.message_game_tutorial_screen_condition_still_target,
                    score = 12,
                    highScore = 38,
                    timeLeft = 21,
                    isGameStarted = true,
                    targets = listOf(
                        ClickCountGameTargetUiState.Image(
                            type = QuickClickGameTargetType.IMAGE_BLUE,
                            x = 0.3f,
                            y = 0.4f,
                            iconRes = R.drawable.ic_target_blue,
                        ),
                    ),
                    isMenuPlaceholderVisible = true,
                    isCompletionDialogDisplayed = false,
                ),
                onStartClicked = {},
                onTargetClicked = {},
                onMenuPlaceholderPositioned = {},
            )
        }
    }
}
