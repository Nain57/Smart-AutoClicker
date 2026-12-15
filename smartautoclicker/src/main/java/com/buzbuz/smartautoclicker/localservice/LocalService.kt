/*
 * Copyright (C) 2024 Kevin Buzeau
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

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.view.KeyEvent

import com.buzbuz.smartautoclicker.core.base.ScenarioRef
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityService
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.ScenarioStartOptions
import com.buzbuz.smartautoclicker.core.common.overlays.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionPostNotification
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.DumbConfigNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.ScenarioPickerNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.SmartConfigNavigator
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.getRevenueNavigator
import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.UserBillingState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.dumb.engine.DumbEngine
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.core.processing.domain.model.DetectionState
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.feature.notifications.ServiceNotificationController
import com.buzbuz.smartautoclicker.feature.notifications.ServiceNotificationListener
import com.buzbuz.smartautoclicker.localservice.projection.MediaProjectionConsentRequester

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LocalService(
    private val context: Context,
    private val overlayWindowsController: OverlayWindowsController,
    private val overlayBackStack: OverlayBackStack,
    private val smartConfigNavigator: SmartConfigNavigator,
    private val dumbConfigNavigator: DumbConfigNavigator,
    scenarioPickerNavigator: ScenarioPickerNavigator,
    private val settingsRepository: SettingsRepository,
    private val smartProcessingRepository: SmartProcessingRepository,
    private val dumbEngine: DumbEngine,
    smartRepository: SmartRepository,
    dumbRepository: IDumbRepository,
    mediaProjectionConsentRequester: MediaProjectionConsentRequester,
    private val tutorialRepository: TutorialRepository,
    private val revenueRepository: IRevenueRepository,
    private val debuggingRepository: DebuggingRepository,
    private val onStart: (notification: Notification, isForeground: Boolean) -> Unit,
    private val onForegroundChanged: (notification: Notification, isForeground: Boolean) -> Unit,
    private val onCollapseNotificationShade: () -> Unit,
    private val onStop: () -> Unit,
) : LocalAccessibilityService {

    /** Scope for this LocalService. */
    private val serviceScope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    /** Coroutine job for the start of engine & ui. */
    private var startJob: Job? = null
    /** Coroutine job applying the [ScenarioStartOptions] once the scenario is loaded. */
    private var startOptionsJob: Job? = null
    /** Coroutine job waiting for the start to complete before cleaning up the scenario. */
    private var stopJob: Job? = null

    /** Controls the notifications for the foreground service. */
    private val notificationController: ServiceNotificationController by lazy {
        ServiceNotificationController(
            context = context,
            settingsRepository = settingsRepository,
            listener = object : ServiceNotificationListener {
                override fun onPlay() = play()
                override fun onPause()= pause()
                override fun onShow() { if (!tutorialRepository.isTutorialStarted()) showMenu() }
                override fun onHide() { if (!tutorialRepository.isTutorialStarted()) hideMenu() }
                override fun onShowScenarios() = showScenarios()
                override fun onStop() = stopScenario()
            }
        )
    }

    /** Switches the loaded scenario from the notification, and tells which one is loaded. */
    private val scenarioSwitcher: ScenarioSwitcher = ScenarioSwitcher(
        scope = serviceScope,
        overlayBackStack = overlayBackStack,
        overlayWindowsController = overlayWindowsController,
        smartConfigNavigator = smartConfigNavigator,
        dumbConfigNavigator = dumbConfigNavigator,
        scenarioPickerNavigator = scenarioPickerNavigator,
        smartProcessingRepository = smartProcessingRepository,
        dumbEngine = dumbEngine,
        smartRepository = smartRepository,
        dumbRepository = dumbRepository,
        requestMediaProjectionConsent = { mediaProjectionConsentRequester.request(context) },
        listener = object : ScenarioSwitcher.Listener {
            override fun onScenarioSwitched(scenarioName: String, isSmart: Boolean, isTypeChanged: Boolean) {
                updateSwitchedScenarioNotification(scenarioName, isSmart, isTypeChanged)
            }
            override fun onStopClicked() = stopScenario()
        },
    )

    /** True if the overlay is started, false if not. */
    internal var isStarted: Boolean = false
        private set

    private val isSmartLoaded: Boolean
        get() = scenarioSwitcher.loadedScenario is ScenarioRef.Smart

    /**
     * True if the loaded scenario has something to play.
     * Smart and dumb engines are never loaded at the same time, and the dumb one forgets its scenario once released.
     */
    private val isPlayable: StateFlow<Boolean> = combine(
        dumbEngine.dumbScenario,
        smartProcessingRepository.canStartDetection.onStart { emit(false) },
    ) { dumbScenario, canStartDetection ->
        dumbScenario?.isValid() ?: canStartDetection
    }.stateIn(serviceScope, SharingStarted.Eagerly, false)

    init {
        val isRunning = combine(dumbEngine.isRunning, smartProcessingRepository.detectionState) { dumbIsRunning, smartState ->
            dumbIsRunning || smartState == DetectionState.DETECTING
        }

        val isTutorialRunning = tutorialRepository.tutorialState.map { it is TutorialState.Started }

        combine(
            isRunning,
            overlayWindowsController.isSuspended,
            isPlayable,
            isTutorialRunning,
        ) { running, isSuspended, playable, tutorialRunning ->
            notificationController.updateNotification(context, running, !isSuspended, playable, tutorialRunning)
        }.launchIn(serviceScope)
    }

    override fun startDumbScenario(dumbScenario: DumbScenario, options: ScenarioStartOptions) {
        if (isStarted) return
        isStarted = true
        scenarioSwitcher.onScenarioLoaded(ScenarioRef.Dumb(dumbScenario.id.databaseId))
        onStart(
            notificationController.createNotification(
                context = context,
                scenarioName = dumbScenario.name,
                isRunning = false,
                isMenuVisible = true,
                isPlayable = isPlayable.value,
                isTutorialRunning = tutorialRepository.isTutorialStarted(),
            ),
            false,
        )

        startJob = serviceScope.launch {
            overlayWindowsController.start(context)
            dumbEngine.init(dumbScenario)

            dumbConfigNavigator.showMainMenu { stopScenario() }

            if (options.autoStart) {
                dumbEngine.startDumbScenario()
                if (options.hideOverlay) hideMenu()
            }
        }

        if (options.autoStart && options.hideOverlay) {
            startOptionsJob = serviceScope.launch {
                startJob?.join()
                stopWhenHiddenDumbScenarioEnds()
            }
        }
    }

    /**
     * Start the overlay UI and instantiates the detection objects.
     *
     * This requires the media projection permission code and its data intent, they both can be retrieved using the
     * results of the activity intent provided by [MediaProjectionManager.createScreenCaptureIntent] (this Intent
     * shows the dialog warning about screen recording privacy). Any attempt to call this method without the
     * correct screen capture intent result will lead to a crash.
     *
     * @param resultCode the result code provided by the screen capture intent activity result callback
     * [android.app.Activity.onActivityResult]
     * @param data the data intent provided by the screen capture intent activity result callback
     * [android.app.Activity.onActivityResult]
     * @param scenario the identifier of the scenario of clicks to be used for detection.
     * @param options the options applied once the scenario is loaded.
     */
    override fun startSmartScenario(resultCode: Int, data: Intent, scenario: Scenario, options: ScenarioStartOptions) {
        if (isStarted) return
        isStarted = true
        scenarioSwitcher.onScenarioLoaded(ScenarioRef.Smart(scenario.id.databaseId))

        onStart(
            notificationController.createNotification(
                context = context,
                scenarioName = scenario.name,
                isRunning = false,
                isMenuVisible = true,
                isPlayable = isPlayable.value,
                isTutorialRunning = tutorialRepository.isTutorialStarted(),
            ),
            true,
        )

        startJob = serviceScope.launch {
            overlayWindowsController.start(context)

            smartProcessingRepository.apply {
                setScenarioId(scenario.id, markAsUsed = true)
                setProjectionErrorHandler { smartConfigNavigator.onMediaProjectionLost() }
            }

            smartConfigNavigator.showMainMenu { stopScenario() }

            smartProcessingRepository.startScreenRecord(
                resultCode = resultCode,
                data = data,
            )
        }

        if (options.autoStart) {
            startOptionsJob = serviceScope.launch {
                startJob?.join()
                autoStartSmartScenario(options.hideOverlay)
            }
        }
    }

    override fun stopScenario() {
        if (!isStarted) return
        isStarted = false
        scenarioSwitcher.release()

        startOptionsJob?.cancel()
        startOptionsJob = null

        stopJob = serviceScope.launch {
            startJob?.join()
            cleanUpScenario()
        }
    }

    override fun release() {
        stopScenario()

        // Cancelling the scope would drop the pending cleanup, leaking the receivers and the overlay state.
        if (stopJob?.isActive == true) {
            stopJob?.cancel()
            startJob?.cancel()
            cleanUpScenario()
        }

        serviceScope.cancel()
    }

    private fun cleanUpScenario() {
        startJob = null
        stopJob = null

        dumbEngine.release()
        overlayBackStack.clear()
        overlayWindowsController.stop()
        smartProcessingRepository.stopScreenRecord()

        onStop()
        notificationController.destroyNotification()
    }

    internal fun onKeyEvent(event: KeyEvent?): Boolean {
        event ?: return false
        return overlayWindowsController.onKeyEvent(event)
    }

    private fun play() {
        serviceScope.launch {
            if (isSmartLoaded && !smartProcessingRepository.isRunning()) {
                startSmartDetection()
            } else if (!isSmartLoaded && !dumbEngine.isRunning.value) {
                dumbEngine.startDumbScenario()
            }
        }
    }

    private fun pause() {
        scenarioSwitcher.pause()
    }

    private fun showScenarios() {
        if (!isStarted) return

        onCollapseNotificationShade()
        // The tutorial scenario can't be switched
        if (tutorialRepository.isTutorialStarted()) return
        // The start options apply to the scenario they were given with
        startOptionsJob?.cancel()
        startOptionsJob = null

        scenarioSwitcher.showScenarioPicker()
    }

    private fun updateSwitchedScenarioNotification(scenarioName: String, isSmart: Boolean, isTypeChanged: Boolean) {
        val notification = notificationController.updateScenarioName(context, scenarioName) ?: return
        if (isTypeChanged) onForegroundChanged(notification, isSmart)
    }

    private fun shouldStartPaywall(): Boolean =
        revenueRepository.userBillingState.value == UserBillingState.AD_REQUESTED &&
                !tutorialRepository.isTutorialStarted()

    /** Without the notification, nothing can show a hidden dumb overlay again once its scenario has ended. */
    private suspend fun stopWhenHiddenDumbScenarioEnds() {
        dumbEngine.isRunning.first { it }
        dumbEngine.isRunning.first { !it }
        if (overlayWindowsController.isSuspended.value && !PermissionPostNotification().checkIfGranted(context)) {
            stopScenario()
        }
    }

    private suspend fun autoStartSmartScenario(hideOverlay: Boolean) {
        // The screen record is started asynchronously, and the detection can only be started once it is recording.
        if (smartProcessingRepository.detectionState.first() != DetectionState.RECORDING) return
        if (!startSmartDetection()) return

        if (hideOverlay && smartProcessingRepository.detectionState.first() == DetectionState.DETECTING) hideMenu()
    }

    /** @return false if the detection was not started because the user refused the paywall. */
    private suspend fun startSmartDetection(): Boolean {
        if (shouldStartPaywall() && !showPaywall()) return false

        smartProcessingRepository.startDetection(
            context = context,
            autoStopDuration = revenueRepository.consumeTrial(),
            liveDebugging = debuggingRepository.isDebugViewEnabled(),
            generateReport = debuggingRepository.isDebugReportEnabled(),
        )
        return true
    }

    /** @return true if the detection can be started once the paywall is closed. */
    private suspend fun showPaywall(): Boolean {
        val wasSuspended = overlayWindowsController.isSuspended.value
        // The overlays would be displayed over the paywall
        overlayWindowsController.setSuspended(true)

        context.getRevenueNavigator().startPaywallActivity(context)
        revenueRepository.paywallFinished.first()

        overlayWindowsController.setSuspended(wasSuspended)
        return revenueRepository.userBillingState.value != UserBillingState.AD_REQUESTED
    }

    private fun hideMenu() {
        overlayWindowsController.setSuspended(true)
    }

    private fun showMenu() {
        overlayWindowsController.setSuspended(false)
    }
}
