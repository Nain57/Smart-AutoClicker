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
package com.buzbuz.smartautoclicker

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.content.Intent
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.base.extensions.requestFilterKeyEvents
import com.buzbuz.smartautoclicker.core.base.extensions.startForegroundMediaProjectionServiceCompat
import com.buzbuz.smartautoclicker.core.base.lifecycle.ActivityLifecycleTracker
import com.buzbuz.smartautoclicker.core.base.notifications.NotificationIds
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityServiceConnection
import com.buzbuz.smartautoclicker.core.common.actions.AndroidActionExecutor
import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.manager.OverlayManager
import com.buzbuz.smartautoclicker.core.common.quality.domain.QualityMetricsMonitor
import com.buzbuz.smartautoclicker.core.common.quality.domain.QualityRepository
import com.buzbuz.smartautoclicker.core.common.navigation.getReviewNavigator
import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.review.ReviewRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.dumb.engine.DumbEngine
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.mainmenu.DumbMainMenuLauncher
import com.buzbuz.smartautoclicker.feature.qstile.domain.QSTileActionHandler
import com.buzbuz.smartautoclicker.feature.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.feature.smart.config.ui.mainmenu.SmartMainMenuLauncher
import com.buzbuz.smartautoclicker.localservice.LocalService

import dagger.hilt.android.AndroidEntryPoint
import java.io.FileDescriptor
import java.io.PrintWriter
import javax.inject.Inject

/**
 * AccessibilityService implementation for the SmartAutoClicker.
 *
 * Started automatically by Android once the user has defined this service has an accessibility service, it provides
 * an API to start and stop the DetectorEngine correctly in order to display the overlay UI and record the screen for
 * clicks detection.
 * This API is offered through the [LocalService] class, which is instantiated in the
 * [LocalAccessibilityServiceConnection] object. This system is used instead of the usual binder interface because
 * an [AccessibilityService] already has its own binder, and it can't be changed. To access this local service,
 * use [LocalAccessibilityServiceConnection].
 *
 * We need this service to be an accessibility service in order to inject the detected event on the currently
 * displayed activity. This injection is made by the [dispatchGesture] method, which is called everytime an event has
 * been detected.
 */
@AndroidEntryPoint
class SmartAutoClickerService : AccessibilityService() {

    @Inject lateinit var localServiceConnection: LocalAccessibilityServiceConnection
    @Inject lateinit var overlayManager: OverlayManager
    @Inject lateinit var overlayWindowsController: OverlayWindowsController
    @Inject lateinit var overlayBackStack: OverlayBackStack
    @Inject lateinit var smartMainMenuLauncher: SmartMainMenuLauncher
    @Inject lateinit var dumbMainMenuLauncher: DumbMainMenuLauncher
    @Inject lateinit var displayConfigManager: DisplayConfigManager
    @Inject lateinit var smartProcessingRepository: SmartProcessingRepository
    @Inject lateinit var dumbEngine: DumbEngine
    @Inject lateinit var bitmapManager: BitmapRepository
    @Inject lateinit var qualityRepository: QualityRepository
    @Inject lateinit var qualityMetricsMonitor: QualityMetricsMonitor
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var revenueRepository: IRevenueRepository
    @Inject lateinit var tileRepository: QSTileRepository
    @Inject lateinit var reviewRepository: ReviewRepository
    @Inject lateinit var appComponentsProvider: AppComponentsProvider
    @Inject lateinit var actionExecutor: AndroidActionExecutor
    @Inject lateinit var debuggingRepository: DebuggingRepository
    @Inject lateinit var tutorialRepository: TutorialRepository
    @Inject lateinit var activityLifecycleTracker: ActivityLifecycleTracker

    override fun onServiceConnected() {
        super.onServiceConnected()

        qualityMetricsMonitor.onServiceConnected()
        actionExecutor.init(this)

        tileRepository.setTileActionHandler(
            object : QSTileActionHandler {
                override fun isRunning(): Boolean = localServiceConnection.isServiceStarted()
                override fun startDumbScenario(dumbScenario: DumbScenario) {
                    localServiceConnection.getLocalService()?.startDumbScenario(dumbScenario)
                }
                override fun startSmartScenario(resultCode: Int, data: Intent, scenario: Scenario) {
                    localServiceConnection.getLocalService()?.startSmartScenario(resultCode, data, scenario)
                }
                override fun stop() {
                    localServiceConnection.getLocalService()?.stopScenario()
                }
            }
        )

        localServiceConnection.onAccessibilityServiceStarted(
            LocalService(
                context = this,
                overlayManager = overlayManager,
                overlayWindowsController = overlayWindowsController,
                overlayBackStack = overlayBackStack,
                smartMainMenuLauncher = smartMainMenuLauncher,
                dumbMainMenuLauncher = dumbMainMenuLauncher,
                appComponentsProvider = appComponentsProvider,
                smartProcessingRepository = smartProcessingRepository,
                dumbEngine = dumbEngine,
                revenueRepository = revenueRepository,
                settingsRepository = settingsRepository,
                debuggingRepository = debuggingRepository,
                tutorialRepository = tutorialRepository,
                onStart = ::onLocalServiceStarted,
                onStop = ::onLocalServiceStopped,
            )
        )
    }

    override fun onUnbind(intent: Intent?): Boolean {
        localServiceConnection.getLocalService()?.apply {
            stopScenario()
            release()
        }
        localServiceConnection.onAccessibilityServiceStopped()

        qualityMetricsMonitor.onServiceUnbind()
        actionExecutor.clear()
        return super.onUnbind(intent)
    }

    private fun onLocalServiceStarted(scenarioId: Long, isSmart: Boolean, serviceNotification: Notification?) {
        reviewRepository.onUserSessionStarted()
        qualityMetricsMonitor.onServiceForegroundStart()

        serviceNotification?.let {
            startForegroundMediaProjectionServiceCompat(NotificationIds.FOREGROUND_SERVICE_NOTIFICATION_ID, it)
        }
        requestFilterKeyEvents(true)

        displayConfigManager.startMonitoring(this)
        tileRepository.setTileScenario(scenarioId = scenarioId, isSmart = isSmart)
    }

    private fun onLocalServiceStopped() {
        qualityMetricsMonitor.onServiceForegroundEnd()
        reviewRepository.onUserSessionStopped()
        actionExecutor.resetState()

        // Starting the review task over one of our activities (e.g. ScenarioActivity stopping the scenario in its
        // onCreate) can desync the activity lifecycle with the system, leading to a crash.
        if (reviewRepository.isUserCandidateForReview() && !activityLifecycleTracker.hasActiveActivity()) {
            Log.i(TAG, "User is candidate for review")
            getReviewNavigator().startReviewActivity(this)
        }

        requestFilterKeyEvents(false)
        stopForeground(STOP_FOREGROUND_REMOVE)

        displayConfigManager.stopMonitoring()
        bitmapManager.clearCache()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)

        // UI_HIDDEN is ignored: it is sent each time the scenario activity closes, which isn't memory pressure.
        when (level) {
            TRIM_MEMORY_RUNNING_LOW,
            TRIM_MEMORY_RUNNING_CRITICAL,
            TRIM_MEMORY_BACKGROUND,
            TRIM_MEMORY_MODERATE,
            TRIM_MEMORY_COMPLETE -> {
                Log.i(TAG, "Trimming memory, level=$level")
                bitmapManager.clearCache()
            }
        }
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean =
        (localServiceConnection.getLocalService() as? LocalService)?.onKeyEvent(event) ?: super.onKeyEvent(event)

    /**
     * Dump the state of the service via adb.
     * adb shell "dumpsys activity service com.buzbuz.smartautoclicker"
     */
    override fun dump(fd: FileDescriptor?, writer: PrintWriter?, args: Array<out String>?) {
        if (writer == null) return

        writer.append("* SmartAutoClickerService:").println()
        writer.append(Dumpable.DUMP_DISPLAY_TAB)
            .append("- isStarted=").append("${localServiceConnection.isServiceStarted()}; ")
            .println()

        displayConfigManager.dump(writer)
        bitmapManager.dump(writer)
        overlayManager.dump(writer)
        overlayWindowsController.dump(writer)
        smartProcessingRepository.dump(writer)
        dumbEngine.dump(writer)
        actionExecutor.dump(writer)
        qualityRepository.dump(writer)

        revenueRepository.dump(writer)
        reviewRepository.dump(writer)
    }

    override fun onInterrupt() { /* Unused */ }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* Unused */ }
}

/** Tag for the logs. */
private const val TAG = "SmartAutoClickerService"