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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash

import android.content.Context
import android.graphics.PixelFormat
import android.view.WindowManager

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.runtime.Composable

import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OVERLAY_WINDOW_TYPE
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayContentProvider
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayRootLayout
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayWindowHost
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.setLayoutInScreenOrigin

import kotlinx.coroutines.flow.StateFlow

/**
 * Fullscreen window displayed over all the other overlay windows, for the FullscreenDestination.
 *
 * Windows of the same type are stacked in their add order: OverlayWindowsController brings it back to the front when
 * another window is added while it exists.
 *
 * It intercepts all the touches, the content can forward some of them to the windows below with
 * [forwardTouchesToWindowsBelow]. As the menu window, it never takes the focus: the back gesture goes to the focused
 * window below, and the back key, filtered by the accessibility service, is given to the windows below if its entry
 * does not consume it.
 *
 * Positions in it are screen positions, cutout and system bars included.
 *
 * @param windowsBelow the windows the touches can be forwarded to, from the top-most to the bottom-most one.
 * @param onWindowRemoved called once the window is removed, after its exit animation if it is destroyed while shown.
 */
internal class SplashWindowHost(
    context: Context,
    backStack: OverlayBackStackImpl,
    content: OverlayContentProvider,
    displayOrientation: StateFlow<Int>,
    windowsBelow: () -> List<OverlayTouchTarget>,
    private val onWindowRemoved: (SplashWindowHost) -> Unit,
) : OverlayWindowHost(context, backStack, content, displayOrientation) {

    private val touchForwarder: TouchForwarder = TouchForwarder(windowsBelow)

    override val layoutParams: WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        OVERLAY_WINDOW_TYPE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        setLayoutInScreenOrigin()
    }

    override fun createRootView(): OverlayRootLayout =
        TouchForwardingRootLayout(context, ::isInputEnabled, touchForwarder)

    override fun onAfterWindowRemoved() {
        onWindowRemoved(this)
    }

    @Composable
    override fun AnimatedVisibilityScope.WindowEntries(
        entries: List<OverlayEntry>,
        entryContent: @Composable AnimatedVisibilityScope.(OverlayEntry) -> Unit,
    ) {
        SplashEntries(entries, touchForwarder, entryContent)
    }
}


