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
package com.buzbuz.smartautoclicker.localservice

import android.util.Log

import androidx.annotation.MainThread

import com.buzbuz.smartautoclicker.R
import com.buzbuz.smartautoclicker.core.base.ScenarioRef
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.engine.DumbEngine
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogButton
import com.buzbuz.smartautoclicker.core.ui.navigation.AlertDialogDestination
import com.buzbuz.smartautoclicker.feature.launcher.ui.overlay.picker.ScenarioPickerLauncher
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.mainmenu.DumbMainMenuLauncher
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.SmartMainMenuLauncher
import com.buzbuz.smartautoclicker.localservice.projection.MediaProjectionConsent

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Opens the overlay scenario picker from the notification, and switches the scenario loaded in the overlay to the
 * picked one.
 *
 * Smart to smart keeps the screen record and only changes the scenario id: everything using the scenario follows
 * [SmartProcessingRepository.scenarioId]. Dumb to smart asks for the MediaProjection consent first, the dumb scenario
 * stays loaded if it is refused.
 *
 * @param scope the main thread scope of the service: a switch is cancelled with it.
 */
internal class ScenarioSwitcher(
    private val scope: CoroutineScope,
    private val overlayBackStack: OverlayBackStack,
    private val overlayWindowsController: OverlayWindowsController,
    private val smartMainMenuLauncher: SmartMainMenuLauncher,
    private val dumbMainMenuLauncher: DumbMainMenuLauncher,
    private val scenarioPickerLauncher: ScenarioPickerLauncher,
    private val smartProcessingRepository: SmartProcessingRepository,
    private val dumbEngine: DumbEngine,
    private val smartRepository: SmartRepository,
    private val dumbRepository: IDumbRepository,
    private val requestMediaProjectionConsent: suspend () -> MediaProjectionConsent?,
    private val listener: Listener,
) {

    interface Listener {

        /**
         * The loaded scenario has changed. Called before the new main menu is shown and, for a smart scenario, before
         * its screen record is started.
         *
         * @param isTypeChanged true if the scenario type has changed: the foreground state must follow it.
         */
        fun onScenarioSwitched(scenarioName: String, isSmart: Boolean, isTypeChanged: Boolean)

        /** The user stopped the scenario from the main menu. */
        fun onStopClicked()
    }

    /** The scenario loaded in the overlay, null if none. */
    var loadedScenario: ScenarioRef? = null
        private set

    private var switchJob: Job? = null
    private var discardAlert: OverlayDestination? = null

    @MainThread
    fun onScenarioLoaded(scenario: ScenarioRef) {
        loadedScenario = scenario
    }

    /** Cancel any switch in progress. The overlay back stack is cleared by the caller. */
    @MainThread
    fun release() {
        switchJob?.cancel()
        switchJob = null
        discardAlert = null
        loadedScenario = null
    }

    /**
     * Pause the scenario, show the overlay and open the scenario picker, closing anything displayed over the main menu.
     * If a scenario edition is in progress, the user must accept to discard the changes first.
     */
    @MainThread
    fun showScenarioPicker() {
        val current = loadedScenario ?: return
        // The main menu is not shown yet, or the MediaProjection consent is being asked
        if (overlayBackStack.topDestination.value == null || switchJob?.isActive == true) return

        pause()
        overlayWindowsController.setSuspended(false)

        val topDestination = overlayBackStack.topDestination.value
        when {
            scenarioPickerLauncher.isShown() -> Unit
            discardAlert != null && topDestination === discardAlert -> Unit
            isEditingScenario(current) -> pushDiscardAlert(current)
            else -> {
                closeOverMainMenu(current)
                pushScenarioPicker(current)
            }
        }
    }

    @MainThread
    fun pause() {
        if (dumbEngine.isRunning.value) dumbEngine.stopDumbScenario()
        if (smartProcessingRepository.isRunning()) smartProcessingRepository.stopDetection()
    }

    private fun isEditingScenario(current: ScenarioRef): Boolean =
        when (current) {
            is ScenarioRef.Smart -> smartMainMenuLauncher.isEditingScenario()
            is ScenarioRef.Dumb -> dumbMainMenuLauncher.isEditingScenario()
        }

    private fun closeOverMainMenu(current: ScenarioRef) {
        when (current) {
            is ScenarioRef.Smart -> smartMainMenuLauncher.closeOverMainMenu()
            is ScenarioRef.Dumb -> dumbMainMenuLauncher.closeOverMainMenu()
        }
    }

    private fun pushDiscardAlert(current: ScenarioRef) {
        val alert = AlertDialogDestination(
            title = R.string.dialog_title_discard_changes,
            message = R.string.dialog_message_discard_changes_scenario_switch,
            confirmButton = AlertDialogButton(R.string.dialog_button_discard) {
                discardAlert = null
                if (loadedScenario != current) return@AlertDialogButton

                closeOverMainMenu(current)
                pushScenarioPicker(current)
            },
            dismissButton = AlertDialogButton(android.R.string.cancel) { discardAlert = null },
        )

        discardAlert = alert
        overlayBackStack.push(alert)
    }

    private fun pushScenarioPicker(current: ScenarioRef) {
        scenarioPickerLauncher.show(
            currentScenario = current,
            onPicked = ::switchScenario,
            onDismissed = {},
        )
    }

    private fun switchScenario(target: ScenarioRef) {
        val current = loadedScenario ?: return
        if (switchJob?.isActive == true) return

        Log.i(TAG, "Switching scenario from $current to $target")
        switchJob = scope.launch {
            when (target) {
                is ScenarioRef.Smart ->
                    if (current is ScenarioRef.Smart) switchSmartToSmart(target) else switchDumbToSmart(target)
                is ScenarioRef.Dumb ->
                    if (current is ScenarioRef.Dumb) switchDumbToDumb(target) else switchSmartToDumb(target)
            }
        }
    }

    private suspend fun switchSmartToSmart(target: ScenarioRef.Smart) {
        val scenario = smartRepository.getScenario(target.id) ?: return logScenarioNotFound(target)

        // Play can be pressed in the notification while the picker is shown
        pause()
        smartProcessingRepository.setScenarioId(scenario.id, markAsUsed = true)

        loadedScenario = target
        listener.onScenarioSwitched(scenario.name, isSmart = true, isTypeChanged = false)
    }

    private suspend fun switchDumbToDumb(target: ScenarioRef.Dumb) {
        val scenario = dumbRepository.getDumbScenario(target.id) ?: return logScenarioNotFound(target)

        pause()
        dumbEngine.release()
        dumbEngine.init(scenario)

        loadedScenario = target
        listener.onScenarioSwitched(scenario.name, isSmart = false, isTypeChanged = false)
    }

    private suspend fun switchSmartToDumb(target: ScenarioRef.Dumb) {
        val scenario = dumbRepository.getDumbScenario(target.id) ?: return logScenarioNotFound(target)

        pause()
        smartProcessingRepository.stopScreenRecord()
        overlayBackStack.clear()
        dumbEngine.init(scenario)

        loadedScenario = target
        listener.onScenarioSwitched(scenario.name, isSmart = false, isTypeChanged = true)
        dumbMainMenuLauncher.showMainMenu(listener::onStopClicked)
    }

    private suspend fun switchDumbToSmart(target: ScenarioRef.Smart) {
        val scenario = smartRepository.getScenario(target.id) ?: return logScenarioNotFound(target)

        pause()
        // The overlay would be displayed over the consent dialog
        overlayWindowsController.setSuspended(true)
        val consent = requestMediaProjectionConsent()
        overlayWindowsController.setSuspended(false)

        if (consent == null) {
            Log.i(TAG, "MediaProjection consent refused, keep $loadedScenario")
            return
        }

        pause()
        dumbEngine.release()
        overlayBackStack.clear()

        loadedScenario = target
        // The foreground service with the media projection type must be started before the projection
        listener.onScenarioSwitched(scenario.name, isSmart = true, isTypeChanged = true)

        smartProcessingRepository.apply {
            setScenarioId(scenario.id, markAsUsed = true)
            setProjectionErrorHandler { smartMainMenuLauncher.onMediaProjectionLost() }
        }
        smartMainMenuLauncher.showMainMenu(listener::onStopClicked)
        smartProcessingRepository.startScreenRecord(consent.resultCode, consent.data)
    }

    private fun logScenarioNotFound(target: ScenarioRef) {
        Log.w(TAG, "Can't switch to $target, scenario not found")
    }
}

private const val TAG = "ScenarioSwitcher"
