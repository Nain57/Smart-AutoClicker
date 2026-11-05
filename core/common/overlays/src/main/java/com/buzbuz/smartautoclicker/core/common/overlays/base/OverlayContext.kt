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
package com.buzbuz.smartautoclicker.core.common.overlays.base

import android.content.Context
import android.content.ContextWrapper
import android.hardware.display.DisplayManager
import android.view.Display

/**
 * Get a context associated with the default display.
 *
 * The views of an overlay can request the display of their context (the text selection floating toolbar does, for
 * instance). As the application context is not associated with any display, such request throws and crashes the
 * application, so the base context of all overlays must be associated with the default display.
 */
private fun Context.createDefaultDisplayContext(): Context {
    val display = getSystemService(DisplayManager::class.java)
        ?.getDisplay(Display.DEFAULT_DISPLAY)
        ?: return this
    return createDisplayContext(display) ?: this
}

/**
 * Context serving the WindowManager of another context.
 *
 * An overlay context is based on a display context, and such context provides its own WindowManager instance, without
 * the accessibility overlay window token AccessibilityService.getSystemService sets on its own one. Adding a
 * TYPE_ACCESSIBILITY_OVERLAY window without that token is rejected with a BadTokenException.
 *
 * AccessibilityService.createDisplayContext only restores that token from Android 11, and only on the context it
 * returns until Android 13, where it started returning a wrapper restoring it for the derived contexts as well. As
 * every overlay derives its context from the one of its parent, the WindowManager of the accessibility service must
 * be kept for the whole overlay stack.
 *
 * @param serviceContext the accessibility service, whose WindowManager is served on the default display.
 */
class OverlayWindowManagerContext(
    private val serviceContext: Context,
) : ContextWrapper(serviceContext.createDefaultDisplayContext()) {

    override fun getSystemService(name: String): Any? =
        if (name == WINDOW_SERVICE) serviceContext.getSystemService(name)
        else super.getSystemService(name)
}
