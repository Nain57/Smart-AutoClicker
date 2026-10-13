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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.window.menu

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner

import com.buzbuz.smartautoclicker.core.common.overlays.compose.keyevent.LocalOverlayKeyEventHandlers

/**
 * Displays [content] fullscreen, below the menu window: the menu stays usable over it, and the rest of the screen
 * touches are given to [content].
 *
 * Only usable in the content of a MenuDestination. The content is part of the composition of the menu: it shares its
 * state, ViewModels, lifecycle and saved state, and is shown and hidden with the menu, following its animations.
 * Positions in it are screen positions.
 *
 * As for the View based menus, [content] is not composed in the menu window: a state declared in it is lost when the
 * menu is hidden. Hoist the state worth keeping in the menu composable.
 *
 * @param visible false to hide the content immediately, letting the touches reach the application below.
 */
@Composable
fun ScreenOverlay(
    visible: Boolean = true,
    content: @Composable () -> Unit,
) {
    val window = LocalScreenOverlayWindow.current
    val parentContext = rememberCompositionContext()
    val alpha = rememberMenuVisibilityAlpha()

    // The Android composition locals of the layer view replace the ones of the entry: give them back
    val entryLocals = arrayOf<ProvidedValue<*>>(
        LocalLifecycleOwner provides LocalLifecycleOwner.current,
        LocalViewModelStoreOwner provides checkNotNull(LocalViewModelStoreOwner.current),
        LocalOnBackPressedDispatcherOwner provides checkNotNull(LocalOnBackPressedDispatcherOwner.current),
        LocalSaveableStateRegistry provides LocalSaveableStateRegistry.current,
        LocalOverlayKeyEventHandlers provides LocalOverlayKeyEventHandlers.current,
        LocalOverlayMenuWindow provides LocalOverlayMenuWindow.current,
    )
    val currentEntryLocals by rememberUpdatedState(entryLocals)
    val currentContent by rememberUpdatedState(content)
    val currentVisible by rememberUpdatedState(visible)
    val currentAlpha by rememberUpdatedState(alpha)

    val layerHolder = remember { arrayOfNulls<ScreenOverlayLayer>(1) }
    DisposableEffect(window, parentContext) {
        val layer = window.addLayer(parentContext) {
            CompositionLocalProvider(*currentEntryLocals) {
                Box(modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = currentAlpha.value }) {
                    currentContent()
                }
            }
        }
        layer?.setVisible(currentVisible)
        layerHolder[0] = layer

        onDispose {
            layerHolder[0] = null
            layer?.let(window::removeLayer)
        }
    }
    SideEffect {
        layerHolder[0]?.setVisible(visible)
    }
}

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
private fun rememberMenuVisibilityAlpha(): State<Float> {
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
