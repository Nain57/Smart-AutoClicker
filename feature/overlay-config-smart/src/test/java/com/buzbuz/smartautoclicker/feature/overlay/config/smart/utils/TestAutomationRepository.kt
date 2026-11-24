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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils

import android.content.Intent

import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationApp
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationConnector
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationMessage
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationRepository

/** Provides a connector for all apps, with the values set by the test. */
internal class TestAutomationRepository : AutomationRepository {

    val connectors: Map<AutomationApp, TestAutomationConnector> =
        AutomationApp.entries.associateWith(::TestAutomationConnector)

    override fun getConnector(app: AutomationApp): TestAutomationConnector =
        connectors.getValue(app)
}

/** The connector does not expect to be called with an invalid message. */
internal class TestAutomationConnector(override val app: AutomationApp) : AutomationConnector {

    var testStatus: AutomationAppStatus = AutomationAppStatus.Ready
    var testPackage: String? = null
    var testMessages: List<AutomationMessage>? = null
    var testExtraNames: ((Collection<String>) -> Map<String, String>)? = null
    var messagesRequestCount: Int = 0

    override fun createIntent(message: String, extras: Map<String, Any>): Intent =
        throw UnsupportedOperationException()

    override fun getReceptionAction(message: String): String {
        check(isValidForReception(message))
        return "com.test.receive.$message"
    }

    override fun getExtraNames(keys: Collection<String>): Map<String, String>? = testExtraNames?.invoke(keys)
    override fun getInstalledPackage(): String? = testPackage
    override suspend fun getStatus(): AutomationAppStatus = testStatus

    override suspend fun getAvailableMessages(): List<AutomationMessage>? {
        messagesRequestCount++
        return testMessages
    }

    override fun isValidForSending(message: String): Boolean = message.isNotEmpty() && ' ' !in message
    override fun isValidForReception(message: String): Boolean = message.isNotEmpty() && ' ' !in message
}
