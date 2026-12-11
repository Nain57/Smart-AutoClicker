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

import java.io.IOException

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
 * Crashes are left out, as Crashlytics already reports them on its own, as well as exits caused by the user.
 *
 * ANRs are also reported by Crashlytics, but without the reason given by the system: when the main thread is idle in
 * the trace, Crashlytics has no root cause. Each ANR is recorded as a non fatal grouped by that reason.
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
                if (lastCheckTimeMs == null) return@forEach

                if (exit.reason == ApplicationExitInfo.REASON_ANR) {
                    recordAnrExit(exit, isScenarioExit)
                } else if (isScenarioExit && exit.reason.isRecordedReason()) {
                    recordScenarioExit(exit, scenarioStartTimeMs)
                }
            }
    }

    /**
     * The description can be replaced by the message of the kill that followed the ANR ("bg anr" for a background
     * process): the subject written by the system at the top of the trace is the reason of the ANR.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun recordAnrExit(exit: ApplicationExitInfo, isScenarioExit: Boolean) {
        val subject = exit.readTraceSubject()
        val anrType = (subject ?: exit.description).toAnrType()
        Log.i(TAG, "Previous ANR: type=$anrType, subject=$subject")

        ProcessAnrException(anrType, subject ?: exit.description).recordNonFatal(
            mapOf(
                "anr_type" to anrType,
                "anr_subject" to subject.orEmpty(),
                "exit_description" to exit.description.orEmpty(),
                "exit_importance" to exit.importance.toString(),
                "exit_pss_kb" to exit.pss.toString(),
                "exit_rss_kb" to exit.rss.toString(),
                "during_scenario" to isScenarioExit.toString(),
            )
        )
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

/** Grouped like [ScenarioProcessKilledException]: each ANR type gets its own frame, and so its own issue. */
internal class ProcessAnrException(anrType: String, reason: String?) :
    Exception("Process not responding: type=$anrType, reason=$reason") {

    init {
        stackTrace = arrayOf(StackTraceElement("ProcessAnr", anrType, null, -1))
    }
}

@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.readTraceSubject(): String? =
    try {
        traceInputStream?.bufferedReader()?.useLines { lines -> lines.findTraceSubject() }
    } catch (ex: IOException) {
        Log.w(TAG, "Can't read the ANR trace", ex)
        null
    }

/** The subject line is part of the header of the trace, written before the threads dumps. */
internal fun Sequence<String>.findTraceSubject(): String? =
    take(TRACE_HEADER_MAX_LINES)
        .firstOrNull { line -> line.startsWith(TRACE_SUBJECT_PREFIX) }
        ?.removePrefix(TRACE_SUBJECT_PREFIX)
        ?.trim()
        ?.ifBlank { null }

private const val TRACE_SUBJECT_PREFIX = "Subject:"
private const val TRACE_HEADER_MAX_LINES = 50

/**
 * The type of an ANR, from the reason the system gives it (e.g. "Input dispatching timed out (...)",
 * "executing service com.package/.Service", "Broadcast of Intent { act=... }").
 *
 * The details after the type and the words naming a component, a process or a duration are dropped: they would
 * split a same type into several issues. They remain in the subject and description keys of the record.
 */
internal fun String?.toAnrType(): String {
    if (isNullOrBlank()) return ANR_TYPE_UNKNOWN

    val type = ANR_DETAILS_SEPARATORS
        .fold(this) { text, separator -> text.substringBefore(separator) }
        .split(' ')
        .filter { word -> word.isNotBlank() && ANR_IDENTIFIER_CHARS.none { char -> char in word } }
        .joinToString(" ")
        .take(ANR_TYPE_MAX_LENGTH)

    return type.ifBlank { ANR_TYPE_UNKNOWN }
}

private val ANR_DETAILS_SEPARATORS = listOf(" (", " {", ": ")
private val ANR_IDENTIFIER_CHARS = "/{}=:0123456789".toSet()
private const val ANR_TYPE_MAX_LENGTH = 100
internal const val ANR_TYPE_UNKNOWN = "UNKNOWN"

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
