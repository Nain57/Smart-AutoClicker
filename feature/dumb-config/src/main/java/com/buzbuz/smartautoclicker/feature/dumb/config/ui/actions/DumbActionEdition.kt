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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.click.DumbClickDestination
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.gesture.DumbGestureDestination
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.pause.DumbPauseDestination

/** Push the configuration dialog of [action], according to its type. */
internal fun OverlayBackStack.pushDumbActionEdition(
    action: DumbAction,
    onSaved: (DumbAction) -> Unit,
    onDeleted: (DumbAction) -> Unit,
) {
    when (action) {
        is DumbAction.DumbClick -> push(
            DumbClickDestination(
                dumbClick = action,
                onDumbClickSaved = onSaved,
                onDumbClickDeleted = onDeleted,
                onDumbClickDiscarded = {},
            )
        )

        is DumbAction.DumbPause -> push(
            DumbPauseDestination(
                dumbPause = action,
                onDumbPauseSaved = onSaved,
                onDumbPauseDeleted = onDeleted,
                onDumbPauseDiscarded = {},
            )
        )

        is DumbAction.DumbGesture -> push(
            DumbGestureDestination(
                dumbGesture = action,
                onDumbGestureSaved = onSaved,
                onDumbGestureDeleted = onDeleted,
                onDumbGestureDiscarded = {},
            )
        )
    }
}
