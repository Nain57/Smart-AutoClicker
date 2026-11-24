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

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyMessage
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository

/** Provides a connector for all apps, with the values set by the test. */
internal class TestThirdPartyRepository : ThirdPartyRepository {

    val connectors: Map<ThirdPartyApp, TestThirdPartyConnector> =
        ThirdPartyApp.entries.associateWith(::TestThirdPartyConnector)

    override fun getConnector(app: ThirdPartyApp): TestThirdPartyConnector =
        connectors.getValue(app)
}

/** The connector does not expect to be called with an invalid message. */
internal class TestThirdPartyConnector(override val app: ThirdPartyApp) : ThirdPartyConnector {

    var testStatus: ThirdPartyAppStatus = ThirdPartyAppStatus.Ready
    var testPackage: String? = null
    var testMessages: List<ThirdPartyMessage>? = null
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
    override suspend fun getStatus(): ThirdPartyAppStatus = testStatus

    override suspend fun getAvailableMessages(): List<ThirdPartyMessage>? {
        messagesRequestCount++
        return testMessages
    }

    override fun isValidForSending(message: String): Boolean = message.isNotEmpty() && ' ' !in message
    override fun isValidForReception(message: String): Boolean = message.isNotEmpty() && ' ' !in message
}
