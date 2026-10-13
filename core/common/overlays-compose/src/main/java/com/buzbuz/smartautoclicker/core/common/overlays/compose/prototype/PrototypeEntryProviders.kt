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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect

import com.buzbuz.smartautoclicker.core.common.overlays.compose.backstack.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.window.OverlayEntryProvider

import javax.inject.Inject
import javax.inject.Singleton

/** State shared by the prototype destinations, displayed in different windows. */
@Singleton
internal class PrototypeSession @Inject constructor() {

    var onStopClicked: (() -> Unit)? = null

    /** Reported by the main menu, displayed in another window by the fullscreen prototype. */
    val briefButtonBounds: MutableState<Rect?> = mutableStateOf(null)
}

internal class SmartMainMenuEntryProvider @Inject constructor(
    private val backStack: OverlayBackStack,
    private val session: PrototypeSession,
) : OverlayEntryProvider<SmartMainMenuDestination>(SmartMainMenuDestination::class) {

    @Composable
    override fun Content(destination: SmartMainMenuDestination) {
        SmartMainMenu(
            onStopClicked = { session.onStopClicked?.invoke() },
            onConfigClicked = { backStack.push(PrototypeDialogDestination(depth = 1)) },
            onBriefClicked = { backStack.push(PrototypeBriefMenuDestination) },
            onTutorialClicked = { backStack.setFullscreen(PrototypeFullscreenDestination) },
            onBriefButtonPositioned = { bounds -> session.briefButtonBounds.value = bounds },
        )
    }
}

internal class PrototypeFullscreenEntryProvider @Inject constructor(
    private val backStack: OverlayBackStack,
    private val session: PrototypeSession,
) : OverlayEntryProvider<PrototypeFullscreenDestination>(PrototypeFullscreenDestination::class) {

    @Composable
    override fun Content(destination: PrototypeFullscreenDestination) {
        PrototypeFullscreen(
            briefButtonBounds = session.briefButtonBounds.value,
            onBriefButtonPressed = { backStack.removeFullscreen() },
            onCloseClicked = { backStack.removeFullscreen() },
            onOpenDialogBelowClicked = { backStack.push(PrototypeDialogDestination(depth = 1)) },
        )
    }
}

internal class PrototypeBriefMenuEntryProvider @Inject constructor(
    private val backStack: OverlayBackStack,
) : OverlayEntryProvider<PrototypeBriefMenuDestination>(PrototypeBriefMenuDestination::class) {

    @Composable
    override fun Content(destination: PrototypeBriefMenuDestination) {
        PrototypeBriefMenu(
            onCloseClicked = { backStack.pop() },
            onItemClicked = { backStack.push(PrototypeDialogDestination(depth = 1)) },
        )
    }
}

internal class PrototypeDialogEntryProvider @Inject constructor(
    private val backStack: OverlayBackStack,
) : OverlayEntryProvider<PrototypeDialogDestination>(PrototypeDialogDestination::class) {

    @Composable
    override fun Content(destination: PrototypeDialogDestination) {
        PrototypeDialog(
            destination = destination,
            onCloseClicked = { backStack.pop() },
            onOpenNestedClicked = { isDisplayedOverPrevious ->
                backStack.push(PrototypeDialogDestination(destination.depth + 1, isDisplayedOverPrevious))
            },
        )
    }
}
