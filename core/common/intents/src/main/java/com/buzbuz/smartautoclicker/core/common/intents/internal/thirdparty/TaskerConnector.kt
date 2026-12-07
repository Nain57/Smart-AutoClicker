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
package com.buzbuz.smartautoclicker.core.common.intents.internal.thirdparty

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.util.Log

import androidx.core.net.toUri

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyMessage
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionTaskerRunTasks

import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import kotlin.random.Random

/**
 * Runs the Tasker tasks by their name. The messages from Tasker are received as a Klick'r event.
 *
 * See https://tasker.joaoapps.com/invoketasks.html and https://tasker.joaoapps.com/contentprovider.html
 */
internal class TaskerConnector @Inject constructor(
    @ApplicationContext context: Context,
    @Dispatcher(IO) ioDispatcher: CoroutineDispatcher,
) : BroadcastThirdPartyConnector(
    context = context,
    ioDispatcher = ioDispatcher,
    app = ThirdPartyApp.TASKER,
    packageNames = listOf("net.dinglisch.android.taskerm", "net.dinglisch.android.tasker"),
) {

    private val runTasksPermission = PermissionTaskerRunTasks()

    override fun createIntent(message: String, extras: Map<String, Any>): Intent =
        Intent(ACTION_TASK, "$DATA_SCHEME_ID:${Random.nextLong()}".toUri()).apply {
            putExtra(EXTRA_VERSION_NUMBER, VERSION_NUMBER)
            putExtra(EXTRA_TASK_NAME, message)

            val names = getExtraNames(extras.keys)
            // Two keys giving the same name are the same variable, with the last value
            val variables = extras.entries.associate { (key, value) -> names.getValue(key) to value.toString() }
            if (variables.isNotEmpty()) {
                putStringArrayListExtra(EXTRA_VARIABLES_NAMES, ArrayList(variables.keys))
                putStringArrayListExtra(EXTRA_VARIABLES_VALUES, ArrayList(variables.values))
            }
        }

    /** The extras are sent as Tasker local variables. */
    override fun getExtraNames(keys: Collection<String>): Map<String, String> =
        keys.distinct()
            .mapIndexed { index, key -> key to key.toTaskerVariableName(index) }
            .toMap()

    override fun isValidForSending(message: String): Boolean =
        message.isNotBlank()

    override fun getInstalledAppStatus(packageName: String): ThirdPartyAppStatus {
        if (!runTasksPermission.checkIfGranted(context)) {
            return ThirdPartyAppStatus.MissingPermission(runTasksPermission)
        }

        val preferences = getPreferences()
        return when {
            !preferences.isEnabled -> ThirdPartyAppStatus.ExternalAccessDisabled(
                // Tasker is enabled from its main screen, not from its preferences
                context.packageManager.getLaunchIntentForPackage(packageName) ?: createPreferencesIntent(),
            )
            !preferences.isExternalAccessAllowed ->
                ThirdPartyAppStatus.ExternalAccessDisabled(createPreferencesIntent())
            else -> ThirdPartyAppStatus.Ready
        }
    }

    override suspend fun getAvailableMessages(): List<ThirdPartyMessage>? = withContext(ioDispatcher) {
        query(TASKS_URI) { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val name = cursor.getStringOrNull(COLUMN_TASK_NAME)
                    if (name.isNullOrBlank()) continue

                    add(
                        ThirdPartyMessage(
                            name = name,
                            group = cursor.getStringOrNull(COLUMN_TASK_PROJECT)?.ifBlank { null },
                        )
                    )
                }
            }
        }?.ifEmpty { null }
    }

    private fun getPreferences(): TaskerPreferences =
        query(PREFERENCES_URI) { cursor ->
            if (cursor.moveToFirst()) {
                TaskerPreferences(
                    isEnabled = cursor.getBooleanOrNull(COLUMN_PREFERENCE_ENABLED) ?: true,
                    isExternalAccessAllowed = cursor.getBooleanOrNull(COLUMN_PREFERENCE_EXTERNAL_ACCESS) ?: true,
                )
            } else null
        } ?: TaskerPreferences()

    private fun createPreferencesIntent(): Intent =
        Intent(ACTION_OPEN_PREFERENCES)
            .putExtra(EXTRA_PREFERENCES_TAB, PREFERENCES_TAB_MISC)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** @return the result of [read], null if it is not available: the provider can be missing, refused or fail. */
    private fun <T> query(uri: Uri, read: (Cursor) -> T?): T? =
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use(read)
        } catch (ex: Exception) {
            Log.w(TAG, "Can't query $uri", ex)
            null
        }

    private fun Cursor.getStringOrNull(columnName: String): String? {
        val index = getColumnIndex(columnName)
        return if (index < 0) null else getString(index)
    }

    private fun Cursor.getBooleanOrNull(columnName: String): Boolean? =
        getStringOrNull(columnName)?.lowercase(Locale.ROOT)?.toBooleanStrictOrNull()
}

/** The preferences of Tasker. When they are not known, nothing tells Tasker can't be used. */
private class TaskerPreferences(
    val isEnabled: Boolean = true,
    val isExternalAccessAllowed: Boolean = true,
)

/**
 * A local variable has no upper case letters, has at least 3 characters after its prefix, only contains letters, digits
 * and underscores, and neither starts nor ends with an underscore.
 *
 * @param index the index of the variable, used when there is nothing valid in this key.
 */
private fun String.toTaskerVariableName(index: Int): String {
    val name = lowercase(Locale.ROOT)
        .replace(INVALID_VARIABLE_CHARACTERS_REGEX, "_")
        .trim('_')

    return VARIABLE_PREFIX + when {
        name.isEmpty() -> "$VARIABLE_DEFAULT_NAME${index + 1}"
        name.length < VARIABLE_MIN_LENGTH -> "${VARIABLE_SHORT_NAME_PREFIX}_$name"
        else -> name
    }
}

private const val TAG = "TaskerConnector"

private const val ACTION_TASK = "net.dinglisch.android.tasker.ACTION_TASK"
private const val DATA_SCHEME_ID = "id"
private const val EXTRA_TASK_NAME = "task_name"
private const val EXTRA_VERSION_NUMBER = "version_number"
private const val VERSION_NUMBER = "1.1"
private const val EXTRA_VARIABLES_NAMES = "varNames"
private const val EXTRA_VARIABLES_VALUES = "varValues"

private const val ACTION_OPEN_PREFERENCES = "net.dinglisch.android.tasker.ACTION_OPEN_PREFS"
private const val EXTRA_PREFERENCES_TAB = "tno"
private const val PREFERENCES_TAB_MISC = 3

private val PREFERENCES_URI = "content://net.dinglisch.android.tasker/prefs".toUri()
private const val COLUMN_PREFERENCE_ENABLED = "enabled"
private const val COLUMN_PREFERENCE_EXTERNAL_ACCESS = "ext_access"

private val TASKS_URI = "content://net.dinglisch.android.tasker/tasks".toUri()
private const val COLUMN_TASK_NAME = "name"
private const val COLUMN_TASK_PROJECT = "project_name"

private const val VARIABLE_PREFIX = "%"
private const val VARIABLE_MIN_LENGTH = 3
/** Name of the variables without a valid name, followed by their position. Same as the Tasker parameters. */
private const val VARIABLE_DEFAULT_NAME = "par"
private const val VARIABLE_SHORT_NAME_PREFIX = "var"
private val INVALID_VARIABLE_CHARACTERS_REGEX = Regex("[^a-z0-9_]")
