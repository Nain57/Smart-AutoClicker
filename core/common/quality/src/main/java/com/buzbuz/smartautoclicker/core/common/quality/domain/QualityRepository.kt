/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.common.quality.domain

import android.content.Context
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.annotation.MainThread
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner

import com.buzbuz.smartautoclicker.core.base.Dumpable
import com.buzbuz.smartautoclicker.core.base.addDumpTabulationLvl
import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.Main
import com.buzbuz.smartautoclicker.core.base.dumpWithTimeout
import com.buzbuz.smartautoclicker.core.common.quality.BuildConfig
import com.buzbuz.smartautoclicker.core.common.quality.data.INVALID_TIME
import com.buzbuz.smartautoclicker.core.common.quality.data.QualityMetrics
import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.io.PrintWriter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QualityRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val qualityMetricsMonitor: QualityMetricsMonitor,
    @Dispatcher(IO) ioDispatcher: CoroutineDispatcher,
    @param:Dispatcher(Main) private val mainDispatcher: CoroutineDispatcher,
) : Dumpable {

    private companion object {
        const val TAG = "QualityManager"
        val TS_DIALOG_DISPLAY_AT_LOSS_COUNT = listOf(1, 3, 7)
    }

    private val coroutineScopeIo: CoroutineScope =
        CoroutineScope(SupervisorJob() + ioDispatcher)

    /** Tells if the troubleshooting dialog has already been displayed for this user session. */
    private var isTroubleshootingDialogDisplayed: Boolean = false

    /** Tells if the troubleshooting dialog must be shown by the AccessibilityTroubleshootingDialogHost. */
    private val _isTroubleshootingDialogVisible: MutableStateFlow<Boolean> = MutableStateFlow(false)
    internal val isTroubleshootingDialogVisible: StateFlow<Boolean> = _isTroubleshootingDialogVisible.asStateFlow()

    private var troubleshootingCompletedCallback: (() -> Unit)? = null

    /**
     * The callback references the activity starting the flow: it can't be called once it is destroyed.
     * The dialog survives a configuration change, but the flow then ends without notifying its completion.
     */
    private val troubleshootingActivityObserver = object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) {
            if ((owner as? ComponentActivity)?.isChangingConfigurations == true) {
                Log.i(TAG, "Activity is recreated, keeping troubleshooting flow without its callback")
                clearTroubleshootingCallback()
            } else {
                Log.i(TAG, "Activity is destroyed, cancelling troubleshooting flow")
                clearTroubleshootingUiFlow()
            }
        }
    }
    private var troubleshootingActivityLifecycle: Lifecycle? = null

    /** The quality at the start of the application session. */
    private val startingQuality: Flow<Quality> = qualityMetricsMonitor.startingQualityMetrics
        .map { metrics -> metrics.toQuality() }

    /** The quality of the current application session. */
    private val _quality: MutableStateFlow<Quality> = MutableStateFlow(Quality.Unknown)
    val quality: StateFlow<Quality> = _quality

    private var backToHighJob: Job? = null

    private val debugQuality: MutableStateFlow<Quality?> =
        MutableStateFlow(null)
    private var debugReceiver: DebugQualityReceiver? = null

    init {
        monitorQuality(startingQuality, debugQuality, _quality).launchIn(coroutineScopeIo)

        if (BuildConfig.DEBUG) {
            debugReceiver = DebugQualityReceiver { quality ->
                debugQuality.value = quality
            }.apply { register(context) }
        }
    }

    /**
     * Starts the ui flow for the troubleshooting, if the user needs it.
     * Once the user has dismissed the ui, [onCompleted] will be called. If the ui doesn't needs to be shown,
     * [onCompleted] will be called immediately.
     */
    fun startTroubleshootingUiFlowIfNeeded(activity: ComponentActivity, onCompleted: () -> Unit) {
        // If the permission has not been removed, or if the dialog has already been displayed, complete.
        if (quality.value != Quality.ExternalIssue || isTroubleshootingDialogDisplayed) {
            onCompleted()
            return
        }

        coroutineScopeIo.launch {
            val metrics = qualityMetricsMonitor.currentQualityMetrics.first()

            TS_DIALOG_DISPLAY_AT_LOSS_COUNT.forEachIndexed { index, triggerLossCount ->
                // Permission has been lost less times than the current threshold, no need for the dialog
                if (metrics.accessibilityLossCount < triggerLossCount) {
                    withContext(mainDispatcher) { onCompleted() }
                    return@launch
                }

                // The dialog has already been displayed for this iteration
                if (metrics.troubleshootingDisplayCount > index) return@forEachIndexed

                Log.i(TAG, "Starting troubleshooting dialog, " +
                        "lossCount=${metrics.accessibilityLossCount}; displayCount=${metrics.troubleshootingDisplayCount}")

                isTroubleshootingDialogDisplayed = true
                qualityMetricsMonitor.onTroubleshootingDisplayed()
                withContext(mainDispatcher) { startTroubleshootingUiFlow(activity, onCompleted) }

                return@launch
            }

            withContext(mainDispatcher) { onCompleted() }
        }
    }

    @MainThread
    fun startTroubleshootingUiFlow(activity: ComponentActivity, onCompleted: (() -> Unit)? = null) {
        clearTroubleshootingUiFlow()

        // A destroyed lifecycle never notifies its observers: the flow could not be cancelled.
        if (activity.lifecycle.currentState == Lifecycle.State.DESTROYED) return

        troubleshootingCompletedCallback = onCompleted
        troubleshootingActivityLifecycle = activity.lifecycle.also { it.addObserver(troubleshootingActivityObserver) }
        _isTroubleshootingDialogVisible.value = true
    }

    /** The troubleshooting dialog is closed by the user. */
    @MainThread
    internal fun onTroubleshootingDialogClosed() {
        val callback = troubleshootingCompletedCallback
        clearTroubleshootingUiFlow()
        callback?.invoke()
    }

    /** Once recreated, the activity displaying the dialog isn't observed: its dialog host tells when it is gone. */
    @MainThread
    internal fun onTroubleshootingDialogHostCleared() {
        if (troubleshootingActivityLifecycle == null) clearTroubleshootingUiFlow()
    }

    private fun clearTroubleshootingUiFlow() {
        clearTroubleshootingCallback()
        _isTroubleshootingDialogVisible.value = false
    }

    private fun clearTroubleshootingCallback() {
        troubleshootingActivityLifecycle?.removeObserver(troubleshootingActivityObserver)
        troubleshootingActivityLifecycle = null
        troubleshootingCompletedCallback = null
    }

    private fun monitorQuality(
        startingQuality: Flow<Quality>,
        debugQuality: Flow<Quality?>,
        currentQuality: MutableStateFlow<Quality>,
    ) : Flow<Quality?> =
        combine(startingQuality, debugQuality) { starting, debug ->
            debug ?: starting
        }.onEach { quality ->
            currentQuality.emit(quality)
            backToHighJob?.cancel()

            quality.backToHighDelay?.let { backToHighDuration ->
                backToHighJob = coroutineScopeIo.launch {
                    delay(backToHighDuration)

                    Log.i(TAG, "Grace period expired, quality is back to High")
                    currentQuality.emit(Quality.High)
                }
            }
        }

    private fun QualityMetrics.toQuality(): Quality = when {
        // Check if that's not the first time the service is started
        lastServiceStartTimeMs == INVALID_TIME ->
            Quality.FirstTime

        // Restart is due to a crash
        lastScenarioStartTimeMs != INVALID_TIME -> {
            Log.i(TAG, "Smart AutoClicker has crashed during it's last session !")
            Quality.Crashed
        }

        // Restart is due to a permission removal
        else -> {
            Log.i(TAG, "Accessibility service permission was removed !")
            Quality.ExternalIssue
        }
    }

    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        val contentPrefix = prefix.addDumpTabulationLvl()

        writer.apply {
            append(prefix).println("* QualityManager:")
            append(contentPrefix)
                .append("- currentQualityMetrics=${qualityMetricsMonitor.currentQualityMetrics.dumpWithTimeout()}; ")
                .append("startingQuality=${startingQuality.dumpWithTimeout()}; ")
                .append("quality=${_quality.value}; ")
                .println()
        }
    }
}
