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
package com.buzbuz.smartautoclicker.core.processing.utils

import android.content.Intent

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyMessage
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository

/** Provides a connector for all apps, each with its own actions for sending and reception. */
internal object TestThirdPartyRepository : ThirdPartyRepository {

    const val MESSAGE_INVALID_FOR_SENDING = "invalidForSending"
    const val MESSAGE_INVALID_FOR_RECEPTION = "invalidForReception"

    override fun getConnector(app: ThirdPartyApp): ThirdPartyConnector =
        TestThirdPartyConnector(app)

    fun getSendingAction(app: ThirdPartyApp, message: String): String = "com.test.send.$app.$message"
    fun getReceptionAction(app: ThirdPartyApp, message: String): String = "com.test.receive.$app.$message"

    /** The connector does not expect to be called with an invalid message. */
    private class TestThirdPartyConnector(override val app: ThirdPartyApp) : ThirdPartyConnector {

        override fun createIntent(message: String, extras: Map<String, Any>): Intent {
            check(isValidForSending(message))
            return Intent(getSendingAction(app, message)).apply {
                extras.forEach { (key, value) -> putExtra(key, "${value::class.simpleName}:$value") }
            }
        }

        override fun getReceptionAction(message: String): String {
            check(isValidForReception(message))
            return getReceptionAction(app, message)
        }

        override fun getExtraNames(keys: Collection<String>): Map<String, String>? = null
        override fun getInstalledPackage(): String? = null
        override suspend fun getStatus(): ThirdPartyAppStatus = ThirdPartyAppStatus.Ready
        override suspend fun getAvailableMessages(): List<ThirdPartyMessage>? = null
        override fun isValidForSending(message: String): Boolean = message != MESSAGE_INVALID_FOR_SENDING
        override fun isValidForReception(message: String): Boolean = message != MESSAGE_INVALID_FOR_RECEPTION
    }
}
