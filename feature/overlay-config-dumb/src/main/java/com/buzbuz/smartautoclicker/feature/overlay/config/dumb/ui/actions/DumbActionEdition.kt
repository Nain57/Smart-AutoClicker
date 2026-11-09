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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.click.DumbClickDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.click.position.DumbClickPositionSelectorDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.pushDumbActionCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.gesture.DumbGestureDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.pause.DumbPauseDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection.DumbActionType
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection.DumbActionTypeSelectionDestination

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

/**
 * Push the type selection of a new action, then the configuration of the created action. The position of a new click
 * is selected on the screen before its configuration.
 *
 * @param isCopyAvailable true to propose the copy of an existing action, false to only propose new actions.
 * @param createAction creates the new action of the selected type, without adding it to the scenario.
 * @param onCreationSaved called with the new action once its configuration is saved: it must be added to the scenario.
 */
internal fun OverlayBackStack.pushDumbActionCreation(
    isCopyAvailable: Boolean,
    createAction: (DumbActionType) -> DumbAction,
    onCreationSaved: (DumbAction) -> Unit,
) {
    push(
        DumbActionTypeSelectionDestination(
            onTypeSelected = { type ->
                when (val action = createAction(type)) {
                    is DumbAction.DumbClick -> push(
                        DumbClickPositionSelectorDestination(
                            initialPosition = action.position,
                            pressDurationMs = action.pressDurationMs,
                            onPositionSelected = { position ->
                                pushNewDumbActionEdition(action.copy(position = position), onCreationSaved)
                            },
                        )
                    )

                    else -> pushNewDumbActionEdition(action, onCreationSaved)
                }
            },
            onCopySelected = { pushDumbActionCopy(onCopySaved = onCreationSaved) }.takeIf { isCopyAvailable },
        )
    )
}

// The new action isn't in the scenario yet, deleting it is discarding it.
private fun OverlayBackStack.pushNewDumbActionEdition(action: DumbAction, onSaved: (DumbAction) -> Unit) {
    pushDumbActionEdition(action = action, onSaved = onSaved, onDeleted = {})
}
