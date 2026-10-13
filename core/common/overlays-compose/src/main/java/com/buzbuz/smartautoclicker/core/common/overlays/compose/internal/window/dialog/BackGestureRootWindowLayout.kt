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

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.KeyEvent
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayRootLayout

/**
 * Receives the back gesture delivered to the window.
 * The back keys filtered by the accessibility service never reach it, so there is no double handling.
 */
@SuppressLint("ViewConstructor") // Only created from code
internal class BackGestureRootWindowLayout(
    context: Context,
    isInputEnabled: () -> Boolean,
    private val onBack: () -> Unit,
) : OverlayRootLayout(context, isInputEnabled) {

    private val onBackInvokedCallback: Any? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) OnBackInvokedCallback { onBack() }
        else null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            findOnBackInvokedDispatcher()?.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                onBackInvokedCallback as OnBackInvokedCallback,
            )
        }
    }

    override fun onDetachedFromWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(
                onBackInvokedCallback as OnBackInvokedCallback,
            )
        }
        super.onDetachedFromWindow()
    }

    /** Without predictive back, the gesture is synthesized as a back key event, dispatched to the focused window. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (super.dispatchKeyEvent(event)) return true
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return false

        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onBack()
        return true
    }
}