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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.menu

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

/** A show/hide animation of the menu content, for the screen overlay to follow it. */
internal class MenuVisibilityAnimation(
    val transition: Transition<EnterExitState>,
    val enterSpec: FiniteAnimationSpec<Float>,
    val exitSpec: FiniteAnimationSpec<Float>,
)

/** The animations the menu content is displayed in, from the outer-most to the inner-most one. */
internal val LocalMenuVisibilityAnimations = staticCompositionLocalOf<List<MenuVisibilityAnimation>> { emptyList() }

internal val LocalScreenOverlayWindow = staticCompositionLocalOf<ScreenOverlayWindow> {
    error("No ScreenOverlayWindow provided: ScreenOverlay is only usable in a menu")
}

/**
 * The layers are not composed in the menu window, its animations can't be applied with modifiers: mirror them with an
 * alpha. Animated in the menu composition, so the menu transitions also wait for them.
 */
@Composable
internal fun rememberMenuVisibilityAlpha(): State<Float> {
    val alphas = LocalMenuVisibilityAnimations.current.map { animation ->
        animation.transition.animateFloat(
            transitionSpec = {
                if (targetState == EnterExitState.Visible) animation.enterSpec else animation.exitSpec
            },
            label = "ScreenOverlayAlpha",
        ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
    }

    return remember(alphas) {
        derivedStateOf { alphas.fold(1f) { alpha, animatedAlpha -> alpha * animatedAlpha.value } }
    }
}
