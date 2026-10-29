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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.buzbuz.smartautoclicker.core.common.designsystem.components.buttons.ActionIconButton
import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ScreenPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.Spotlight
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.FullscreenDestination
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.core.ui.R as UiR

/** The instructions of the current tutorial step, over the overlay UI. */
internal data object TutorialSpotlightDestination : FullscreenDestination

@Composable
internal fun TutorialSpotlightScreen(
    viewModel: TutorialSpotlightViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TutorialSpotlight(
        uiState = uiState,
        onSkipClicked = viewModel::skipTutorial,
        onNextClicked = viewModel::toNextStep,
        onTargetClicked = viewModel::onTargetClicked,
    )
}

/**
 * Dims the screen, except the target of the step, and displays the instructions in the half of the screen without it.
 * The touches on the target are forwarded to the overlay UI below.
 *
 * @param onTargetClicked called once a gesture on the target is completed.
 */
@Composable
internal fun TutorialSpotlight(
    uiState: TutorialSpotlightUiState,
    onSkipClicked: () -> Unit,
    onNextClicked: () -> Unit,
    onTargetClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loadedState = uiState as? TutorialSpotlightUiState.Loaded

    Box(modifier = modifier.fillMaxSize()) {
        Spotlight(
            target = loadedState?.target,
            onTargetGestureEnd = { isCompleted -> if (isCompleted) onTargetClicked() },
        )

        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                CompositionLocalProvider(LocalContentColor provides Color.White) {
                    ActionIconButton(
                        icon = UiR.drawable.ic_cancel,
                        contentDescription = stringResource(R.string.button_text_tutorial_close),
                        onClick = onSkipClicked,
                        modifier = Modifier.padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
                    )
                }

                if (loadedState?.isInstructionsInTopHalf == true) InstructionsArea(loadedState)
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (loadedState?.isInstructionsInTopHalf == false) InstructionsArea(loadedState)
                }

                if (loadedState?.isNextButtonVisible == true) {
                    Button(
                        onClick = onNextClicked,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = KlickrTheme.spacing.xl, vertical = KlickrTheme.spacing.xxl),
                    ) {
                        Text(text = stringResource(R.string.button_text_tutorial_next))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.InstructionsArea(uiState: TutorialSpotlightUiState.Loaded) {
    Box(
        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = INSTRUCTIONS_HORIZONTAL_MARGIN),
        contentAlignment = Alignment.Center,
    ) {
        TutorialInstructionsCard(
            instructionsRes = uiState.instructionsRes,
            image = uiState.image,
        )
    }
}

private val INSTRUCTIONS_HORIZONTAL_MARGIN = 40.dp

@ScreenPreviews
@Composable
private fun TutorialSpotlightPreview() {
    KlickrTheme(dynamicColor = false) {
        TutorialSpotlight(
            uiState = TutorialSpotlightUiState.Loaded(
                instructionsRes = R.string.message_tutorial_color_conditions_step_3,
                image = null,
                isNextButtonVisible = false,
                target = Rect(left = 40f, top = 1500f, right = 200f, bottom = 1660f),
                isInstructionsInTopHalf = true,
            ),
            onSkipClicked = {},
            onNextClicked = {},
            onTargetClicked = {},
        )
    }
}
