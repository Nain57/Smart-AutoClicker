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

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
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
 * Dims the screen, except the target of the step, and displays the instructions between the target and the edge of
 * the screen of the selected half. The touches on the target are forwarded to the overlay UI below.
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
    var closeButtonHeightPx by remember { mutableIntStateOf(0) }
    var nextButtonHeightPx by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Spotlight(
            target = loadedState?.target,
            onTargetGestureEnd = { isCompleted -> if (isCompleted) onTargetClicked() },
        )

        if (loadedState != null) {
            InstructionsArea(
                uiState = loadedState,
                screenHeightPx = constraints.maxHeight,
                closeButtonHeightPx = closeButtonHeightPx,
                nextButtonHeightPx = if (loadedState.isNextButtonVisible) nextButtonHeightPx else 0,
            )
        }

        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                ActionIconButton(
                    icon = UiR.drawable.ic_cancel,
                    contentDescription = stringResource(R.string.button_text_tutorial_close),
                    onClick = onSkipClicked,
                    modifier = Modifier
                        .onSizeChanged { closeButtonHeightPx = it.height }
                        .padding(horizontal = KlickrTheme.spacing.l, vertical = KlickrTheme.spacing.m),
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            if (loadedState?.isNextButtonVisible == true) {
                Button(
                    onClick = onNextClicked,
                    modifier = Modifier
                        .onSizeChanged { nextButtonHeightPx = it.height }
                        .fillMaxWidth()
                        .padding(horizontal = KlickrTheme.spacing.xl, vertical = KlickrTheme.spacing.xxl),
                ) {
                    Text(text = stringResource(R.string.button_text_tutorial_next))
                }
            }
        }
    }
}

/**
 * Centers the instructions between the buttons and the target, so they can use more than half of the screen when the
 * target is close to the other edge. They scroll if there is still not enough space.
 */
@Composable
private fun InstructionsArea(
    uiState: TutorialSpotlightUiState.Loaded,
    screenHeightPx: Int,
    closeButtonHeightPx: Int,
    nextButtonHeightPx: Int,
) {
    val density = LocalDensity.current
    val insets = WindowInsets.safeDrawing
    val target = uiState.target?.takeUnless { it.isEmpty }

    var topPx = (insets.getTop(density) + closeButtonHeightPx).toFloat()
    var bottomPx = (insets.getBottom(density) + nextButtonHeightPx).toFloat()
    if (target != null) {
        if (uiState.isInstructionsInTopHalf) bottomPx = maxOf(bottomPx, screenHeightPx - target.top)
        else topPx = maxOf(topPx, target.bottom)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = with(density) { topPx.toDp() },
                bottom = with(density) { bottomPx.toDp() },
            )
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = INSTRUCTIONS_HORIZONTAL_MARGIN, vertical = KlickrTheme.spacing.m),
        contentAlignment = Alignment.Center,
    ) {
        TutorialInstructionsCard(
            instructionsRes = uiState.instructionsRes,
            image = uiState.image,
            isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE,
            modifier = Modifier.verticalScroll(rememberScrollState()),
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
                image = TutorialInstructionsImageUiState(
                    imageRes = R.drawable.tutorial_instructions_pixel_picker,
                    descriptionRes = R.string.message_tutorial_color_conditions_step_secondary_6,
                ),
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
