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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack

/**
 * A screen of the overlay UI.
 *
 * Not sealed: feature modules declare their own destinations. The window a destination is displayed in is defined by
 * the sub interface it implements.
 */
interface OverlayDestination

/** Displayed in the floating, non focusable menu window. Touches outside of it reach the application below. */
interface MenuDestination : OverlayDestination

/** Displayed in the focusable, fullscreen dialog window. */
interface DialogDestination : OverlayDestination {

    /**
     * True to display this dialog over the previous one, if the previous entry of the back stack is a dialog. False to
     * hide the previous dialog while this one is displayed.
     */
    val isDisplayedOverPrevious: Boolean
        get() = false
}

/**
 * Displayed in the fullscreen window, over all the other windows, for the splash screens over the overlay UI
 * (tutorials...).
 *
 * Not part of the back stack, it can't be pushed: set it with [OverlayBackStack.setFullscreen]. The back stack below
 * it keeps working, and its top entry stays RESUMED.
 */
interface FullscreenDestination : OverlayDestination
