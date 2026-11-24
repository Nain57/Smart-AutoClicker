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
package com.buzbuz.smartautoclicker.core.common.intents.automation.internal

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log

import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationApp
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationConnector
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationMessage

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Default connector, for the applications able to send and receive broadcasts.
 *
 * Both directions use a broadcast owned by Klick'r, with the message as the name of the event. It is implicit, as not all
 * applications can receive a targeted one. There is one action per event: some applications can't filter on an extra.
 *
 * @param packageNames the packages of the application, starting with the one to propose when none is installed.
 */
internal open class BroadcastAutomationConnector(
    protected val context: Context,
    protected val ioDispatcher: CoroutineDispatcher,
    final override val app: AutomationApp,
    private val packageNames: List<String>,
) : AutomationConnector {

    override fun createIntent(message: String, extras: Map<String, Any>): Intent =
        Intent(getEventAction(message)).apply {
            extras.forEach { (key, value) -> putTypedExtra(key, value) }
        }

    override fun getReceptionAction(message: String): String =
        getEventAction(message)

    override fun getExtraNames(keys: Collection<String>): Map<String, String>? = null

    final override fun getInstalledPackage(): String? =
        packageNames.firstOrNull(::isPackageInstalled)

    final override suspend fun getStatus(): AutomationAppStatus = withContext(ioDispatcher) {
        getInstalledPackage()?.let(::getInstalledAppStatus)
            ?: AutomationAppStatus.NotInstalled(packageNames.first())
    }

    /** Called on the IO dispatcher. */
    protected open fun getInstalledAppStatus(packageName: String): AutomationAppStatus =
        AutomationAppStatus.Ready

    override suspend fun getAvailableMessages(): List<AutomationMessage>? = null

    override fun isValidForSending(message: String): Boolean =
        EVENT_NAME_REGEX.matches(message)

    override fun isValidForReception(message: String): Boolean =
        EVENT_NAME_REGEX.matches(message)

    private fun getEventAction(eventName: String): String =
        EVENT_ACTION_PREFIX + eventName

    private fun isPackageInstalled(packageName: String): Boolean =
        try {
            // A disabled application can't be used, and is enabled again from the same place it is installed
            context.packageManager.getApplicationInfo(packageName, 0).enabled
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    private fun Intent.putTypedExtra(key: String, value: Any) {
        when (value) {
            is Byte -> putExtra(key, value)
            is Boolean -> putExtra(key, value)
            is Char -> putExtra(key, value)
            is Double -> putExtra(key, value)
            is Int -> putExtra(key, value)
            is Float -> putExtra(key, value)
            is Short -> putExtra(key, value)
            is String -> putExtra(key, value)
            else -> Log.w(TAG, "Unsupported type for extra $key, ignoring it")
        }
    }
}

private const val TAG = "BroadcastAutomationConnector"

private const val EVENT_ACTION_PREFIX = "com.buzbuz.smartautoclicker.event."
private val EVENT_NAME_REGEX = Regex("[A-Za-z0-9_]+")
