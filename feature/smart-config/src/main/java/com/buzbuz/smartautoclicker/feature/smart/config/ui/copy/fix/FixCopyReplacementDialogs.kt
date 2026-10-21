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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.copy.fix

import android.util.Log

import com.buzbuz.smartautoclicker.core.common.overlays.dialog.OverlayDialog
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event


// TODO: ScreenConditionSelectionDialog is migrated to the Compose overlays, it can't be displayed over this dialog
//  until this one is migrated too. Push it with the candidates.
@Suppress("UnusedReceiverParameter", "UNUSED_PARAMETER")
internal fun OverlayDialog.showReplaceScreenConditionDialog(
    candidates: List<ScreenCondition>,
    onScreenConditionSelected: (ScreenCondition) -> Unit,
) {
    Log.w(TAG, "Screen condition selection is not available yet")
}

/**
 * The events toggles selection requires an edited action in the edition repository to create the toggles.
 * Callers must start it before calling this method, and stop it in both callbacks.
 */
// TODO: EventTogglesDialog is migrated to the Compose overlays, it can't be displayed over this dialog until this one
//  is migrated too. Push an EventTogglesDestination with the scenario events and the action toggles, and call
//  onDismissed if it is closed without confirmation.
@Suppress("UnusedReceiverParameter", "UNUSED_PARAMETER")
internal fun OverlayDialog.showReplaceEventToggleDialog(
    scenarioEvents: List<Event>,
    action: ToggleEvent,
    onEventTogglesSelected: (List<EventToggle>) -> Unit,
    onDismissed: () -> Unit,
) {
    Log.w(TAG, "Events toggles selection is not available yet")
    onDismissed()
}

// TODO: CounterSelectionDialog is migrated to the Compose overlays, it can't be displayed over this dialog until
//  this one is migrated too.
@Suppress("UnusedReceiverParameter", "UNUSED_PARAMETER")
internal fun OverlayDialog.showReplaceCounterDialog(onCounterSelected: (String) -> Unit) {
    Log.w(TAG, "Counter selection is not available yet")
}

private const val TAG = "FixCopyReplacementDialogs"
