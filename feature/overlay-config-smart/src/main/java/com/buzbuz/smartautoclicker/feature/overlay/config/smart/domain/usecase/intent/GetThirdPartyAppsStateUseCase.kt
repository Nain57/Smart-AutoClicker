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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyConnector
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.ThirdPartyAppState

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import javax.inject.Inject

/** Provides the state of the third party apps on this device, known once [refresh] is called. */
class GetThirdPartyAppsStateUseCase @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    private val thirdPartyRepository: ThirdPartyRepository,
) {

    private val appsState: MutableStateFlow<Map<ThirdPartyApp, ThirdPartyAppState>> = MutableStateFlow(emptyMap())

    /** An app is missing until its state is known. The last known state is kept during a refresh. */
    operator fun invoke(): StateFlow<Map<ThirdPartyApp, ThirdPartyAppState>> =
        appsState.asStateFlow()

    /**
     * Get the state of all apps, independently: an app can be slow to answer.
     * @param withMessages true to also get the messages of the apps, only needed to send them.
     */
    suspend fun refresh(withMessages: Boolean): Unit = coroutineScope {
        ThirdPartyApp.entries.forEach { app ->
            launch { refresh(thirdPartyRepository.getConnector(app), withMessages) }
        }
    }

    private suspend fun refresh(connector: ThirdPartyConnector, withMessages: Boolean) {
        val status = connector.getStatus()
        val packageName = withContext(ioDispatcher) { connector.getInstalledPackage() }
        val icon = withContext(ioDispatcher) { packageName?.let(::getApplicationIcon) }
        appsState.update { states ->
            val messages = states[connector.app]?.messages
            states + (connector.app to ThirdPartyAppState(status, icon, messages, packageName))
        }

        if (!withMessages) return

        val messages = connector.getAvailableMessages()
        appsState.update { states ->
            states + (connector.app to ThirdPartyAppState(status, icon, messages, packageName))
        }
    }

    private fun getApplicationIcon(packageName: String): Drawable? =
        try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
}
