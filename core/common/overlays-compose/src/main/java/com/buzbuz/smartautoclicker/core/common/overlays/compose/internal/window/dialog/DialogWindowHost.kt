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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.dialog

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.WindowInsets
import android.view.WindowManager

import androidx.annotation.MainThread
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayBackStackImpl
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack.OverlayEntry
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OVERLAY_WINDOW_TYPE
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayContentProvider
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayRootLayout
import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayWindowHost

import kotlinx.coroutines.flow.StateFlow

/**
 * Fullscreen and focusable window, allowing text input. Every dialog of the back stack is displayed in this single
 * window: navigating between dialogs is only a recomposition.
 *
 * As the View based dialogs, the dialogs are displayed in expanded and non draggable bottom sheets. The scrims are
 * drawn by the composition instead of using FLAG_DIM_BEHIND, so they fade while the sheets slide.
 *
 * Back is handled for the key and the gesture, all going through [onBackPressed]:
 * - the key is filtered by the accessibility service, before reaching any window, and given by
 * OverlayWindowsController.
 * - the gesture is delivered to the focused window: as an OnBackInvokedCallback when predictive back is enabled
 * (Android 16+, targetSdk 36+), or as a back key event synthesized in the window otherwise.
 *
 * @param onBackFallback called when the top dialog has no BackHandler consuming back.
 */
internal class DialogWindowHost(
    context: Context,
    backStack: OverlayBackStackImpl,
    content: OverlayContentProvider,
    displayOrientation: StateFlow<Int>,
    private val onBackFallback: () -> Unit,
) : OverlayWindowHost(context, backStack, content, displayOrientation) {

    override val layoutParams: WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        OVERLAY_WINDOW_TYPE,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        // Deprecated from Android 11, where fitInsetsTypes below resizes for the ime. Still required before.
        softInputMode = @Suppress("DEPRECATION") WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        // The scrim is drawn behind the system bars and the cutout, the sheets handle those insets themselves.
        // Only the ime is still fitted by the window, to keep the resize when the keyboard is shown.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            fitInsetsTypes = WindowInsets.Type.ime()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    // The scrims and the sheets have their own animations, see DialogEntries
    override val windowEnterTransition: EnterTransition = EnterTransition.None
    override val windowExitTransition: ExitTransition = ExitTransition.None

    /**
     * Give back to the top dialog only, never to a dialog displayed below it.
     *
     * Dropped while the top dialog is not RESUMED: during the show and hide animations, as the touches. The window keeps
     * the focus during its exit animation, a back received meanwhile is for the window below, but it can't be forwarded.
     */
    @MainThread
    fun onBackPressed() {
        val top = backStack.top ?: return
        if (top.destination !is DialogDestination || !top.isResumed) {
            Log.d(TAG, "Back dropped: $top is not a resumed dialog")
            return
        }

        if (top.onBackPressed()) Log.d(TAG, "Back consumed by a BackHandler of $top")
        else onBackFallback()
    }

    override fun createRootView(): OverlayRootLayout =
        BackGestureRootWindowLayout(context, ::isInputEnabled, ::onBackPressed)

    @Composable
    override fun AnimatedVisibilityScope.WindowEntries(
        entries: List<OverlayEntry>,
        entryContent: @Composable AnimatedVisibilityScope.(OverlayEntry) -> Unit,
    ) {
        DialogEntries(entries, entryContent)
    }
}

private const val TAG = "DialogWindowHost"
