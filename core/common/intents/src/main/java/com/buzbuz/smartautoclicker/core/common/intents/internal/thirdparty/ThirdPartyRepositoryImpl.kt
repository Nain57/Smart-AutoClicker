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

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ThirdPartyRepositoryImpl @Inject constructor(
    connectors: Set<@JvmSuppressWildcards ThirdPartyConnector>,
) : ThirdPartyRepository {

    private val connectorByApp: Map<ThirdPartyApp, ThirdPartyConnector> = connectors.associateBy { it.app }

    override fun getConnector(app: ThirdPartyApp): ThirdPartyConnector =
        connectorByApp.getValue(app)
}
