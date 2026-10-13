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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.prototype

import android.content.Context
import android.view.KeyEvent

import androidx.annotation.MainThread

import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayBackStack

import java.io.PrintWriter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Displays the [SmartMainMenu] prototype in place of the View based smart main menu.
 *
 * Keeps the Compose types out of its API: the callers don't need the Compose compiler. The UI of its destinations is
 * registered by [PrototypeOverlayEntries].
 */
@Singleton
class SmartMainMenuPrototype @Inject internal constructor(
    private val windowsController: OverlayWindowsController,
    private val backStack: OverlayBackStack,
    private val session: PrototypeSession,
) : Dumpable {

    /** @param context must serve the WindowManager of the accessibility service. */
    @MainThread
    fun start(context: Context, onStopClicked: () -> Unit) {
        session.onStopClicked = onStopClicked
        windowsController.start(context)
        backStack.clear()
        backStack.push(SmartMainMenuDestination)
    }

    @MainThread
    fun stop() {
        backStack.clear()
        windowsController.stop()
        windowsController.setSuspended(false)
        session.onStopClicked = null
    }

    @MainThread
    fun setHidden(hidden: Boolean) {
        windowsController.setSuspended(hidden)
    }

    @MainThread
    fun onKeyEvent(event: KeyEvent): Boolean =
        windowsController.onKeyEvent(event)

    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        windowsController.dump(writer, prefix)
    }
}
