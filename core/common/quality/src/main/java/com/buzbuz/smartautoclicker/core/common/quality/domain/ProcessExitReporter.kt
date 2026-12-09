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
package com.buzbuz.smartautoclicker.core.common.quality.domain

import android.app.ActivityManager
import android.annotation.SuppressLint
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.base.extensions.recordNonFatal
import com.buzbuz.smartautoclicker.core.common.quality.data.INVALID_TIME
import com.buzbuz.smartautoclicker.core.common.quality.data.QualityDataSource

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Logs the reasons of the previous process deaths, as provided by Android.
 *
 * The exit that ended a running scenario is also recorded as a non fatal, to know which manufacturers kill the app.
 * Crashes and ANRs are left out, as Crashlytics already reports them on its own, as well as exits caused by the user.
 */
@Singleton
class ProcessExitReporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val qualityDataSource: QualityDataSource,
    @Dispatcher(IO) ioDispatcher: CoroutineDispatcher,
) {

    private val coroutineScopeIo: CoroutineScope =
        CoroutineScope(SupervisorJob() + ioDispatcher)

    fun reportPreviousExits() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        coroutineScopeIo.launch { checkPreviousExits() }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private suspend fun checkPreviousExits() {
        val activityManager = context.getSystemService(ActivityManager::class.java) ?: return
        val exits = activityManager.getHistoricalProcessExitReasons(context.packageName, 0, MAX_EXIT_COUNT)

        val scenarioStartTimeMs = qualityDataSource.qualityMetrics().first().lastScenarioStartTimeMs
        val lastCheckTimeMs = qualityDataSource.swapLastProcessExitCheckTimeMs(System.currentTimeMillis())

        // The scenario start time is only cleared by the next scenario stop: later exits are not scenario ones.
        val scenarioExit =
            if (scenarioStartTimeMs == INVALID_TIME) null
            else exits.filter { it.timestamp >= scenarioStartTimeMs }.minByOrNull { it.timestamp }

        exits
            .filter { exit -> lastCheckTimeMs == null || exit.timestamp > lastCheckTimeMs }
            .sortedBy { exit -> exit.timestamp }
            .forEach { exit ->
                val isScenarioExit = exit == scenarioExit
                Log.i(TAG, "Previous process exit: ${exit.toLogString()}, duringScenario=$isScenarioExit")

                // Without a previous check, the history can hold exits from long ago.
                if (lastCheckTimeMs != null && isScenarioExit && exit.reason.isRecordedReason()) {
                    recordScenarioExit(exit, scenarioStartTimeMs)
                }
            }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun recordScenarioExit(exit: ApplicationExitInfo, scenarioStartTimeMs: Long) {
        val reasonName = exit.reason.toReasonName()
        ScenarioProcessKilledException(reasonName, exit.description).recordNonFatal(
            mapOf(
                "exit_reason" to reasonName,
                "exit_status" to exit.status.toString(),
                "exit_description" to exit.description.orEmpty(),
                "exit_importance" to exit.importance.toString(),
                "exit_pss_kb" to exit.pss.toString(),
                "exit_rss_kb" to exit.rss.toString(),
                "scenario_duration_ms" to (exit.timestamp - scenarioStartTimeMs).toString(),
            )
        )
    }
}

/** Crashlytics groups issues by stack trace: each reason gets its own frame, and so its own issue. */
internal class ScenarioProcessKilledException(reasonName: String, description: String?) :
    Exception("Process killed during scenario: reason=$reasonName, description=$description") {

    init {
        stackTrace = arrayOf(StackTraceElement("ProcessExit", reasonName, null, -1))
    }
}

@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.toLogString(): String =
    "reason=${reason.toReasonName()}, status=$status, importance=$importance, timestamp=$timestamp, " +
            "description=$description, pss=${pss}kB, rss=${rss}kB"

private fun Int.toReasonName(): String = when (this) {
    ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
    ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
    ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
    ApplicationExitInfo.REASON_CRASH -> "CRASH"
    ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
    ApplicationExitInfo.REASON_ANR -> "ANR"
    ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
    ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
    ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
    ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
    ApplicationExitInfo.REASON_USER_STOPPED -> "USER_STOPPED"
    ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
    ApplicationExitInfo.REASON_OTHER -> "OTHER"
    ApplicationExitInfo.REASON_FREEZER -> "FREEZER"
    ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE -> "PACKAGE_STATE_CHANGE"
    ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "PACKAGE_UPDATED"
    else -> "UNKNOWN_$this"
}

// Compile time constants, only compared to the reasons of an ApplicationExitInfo, available from R.
@SuppressLint("InlinedApi")
private val REASONS_NOT_RECORDED = setOf(
    // Already reported by Crashlytics on its own
    ApplicationExitInfo.REASON_CRASH,
    ApplicationExitInfo.REASON_CRASH_NATIVE,
    ApplicationExitInfo.REASON_ANR,
    // Caused by the user or an app update, not by the system
    ApplicationExitInfo.REASON_USER_STOPPED,
    ApplicationExitInfo.REASON_PERMISSION_CHANGE,
    ApplicationExitInfo.REASON_PACKAGE_UPDATED,
    ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE,
)

/** MIUI and HyperOS task killers force stop the app, which is reported like a stop requested by the user. */
private fun Int.isRecordedReason(): Boolean = when (this) {
    in REASONS_NOT_RECORDED -> false
    ApplicationExitInfo.REASON_USER_REQUESTED -> isXiaomiDevice()
    else -> true
}

private fun isXiaomiDevice(): Boolean =
    Build.MANUFACTURER.lowercase() in XIAOMI_MANUFACTURERS

private val XIAOMI_MANUFACTURERS = setOf("xiaomi", "redmi", "poco")

private const val MAX_EXIT_COUNT = 16
private const val TAG = "ProcessExitReporter"
