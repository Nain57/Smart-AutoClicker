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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.buzbuz.smartautoclicker.core.common.overlays.compose.LocalOverlayMenuWindow

import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.keyevent.LocalOverlayKeyEventHandlers
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.menu.LocalScreenOverlayWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.menu.ScreenOverlayLayer
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.menu.rememberMenuVisibilityAlpha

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
