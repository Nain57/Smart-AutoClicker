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
package com.buzbuz.smartautoclicker.core.common.qstile

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.ui.BaseQSTileService

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import javax.inject.Singleton

/**
 * Keeps the tile service components in sync with the bindings: a slot's component is enabled while it is bound, so
 * only bound slots are listed in the Quick Settings editor. Also requests a tile update each time a bound slot state
 * changes.
 */
@Singleton
class QSTileComponentsSync @Inject internal constructor(
    @param:ApplicationContext private val context: Context,
    @param:Dispatcher(IO) ioDispatcher: CoroutineDispatcher,
    private val appComponentsProvider: AppComponentsProvider,
    private val qsTileRepository: QSTileRepository,
) {

    private val coroutineScope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private var isStarted: Boolean = false

    /** Start the sync. The tile services must be registered in [AppComponentsProvider] before. */
    fun start() {
        if (isStarted) return
        isStarted = true

        appComponentsProvider.tileServiceComponentNames.forEachIndexed { index, componentName ->
            val slot = index + 1

            coroutineScope.launch {
                var isEnabled = context.packageManager.isComponentEnabled(componentName)
                val isBound = qsTileRepository.tileBindings
                    .map { bindings -> bindings.any { it.slot == slot } }
                    .distinctUntilChanged()

                // The state only triggers the tile updates: its initial value is Unbound, even for a bound slot.
                combine(isBound, qsTileRepository.slotState(slot), ::Pair).collect { (bound, _) ->
                    if (bound != isEnabled) {
                        // Some SystemUI versions (API 30) keep the tile of a disabled component in the panel, frozen in
                        // its last state: let the tile show itself as unbound before disabling it.
                        if (!bound) {
                            BaseQSTileService.requestTileUpdate(context, componentName)
                            delay(COMPONENT_UNBOUND_UPDATE_DELAY)
                        }

                        context.packageManager.setComponentEnabled(componentName, bound)
                        isEnabled = bound

                        // SystemUI recreates a tile already in the panel once it receives the package change. Binding
                        // the service before that gives it the token of the old tile, and SystemUI never reads its
                        // updates (it binds the same service again and gets the binder with the old token).
                        if (bound) delay(COMPONENT_ENABLED_SETTLE_DELAY)
                    }
                    if (bound) BaseQSTileService.requestTileUpdate(context, componentName)
                }
            }
        }
    }

    private fun PackageManager.isComponentEnabled(componentName: ComponentName): Boolean =
        getComponentEnabledSetting(componentName) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED

    private fun PackageManager.setComponentEnabled(componentName: ComponentName, enabled: Boolean) {
        Log.i(TAG, "Set tile component $componentName enabled=$enabled")

        setComponentEnabledSetting(
            componentName,
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}

/** The package change broadcast is sent 1s after the change, let SystemUI handle it. */
internal val COMPONENT_ENABLED_SETTLE_DELAY: Duration = 3.seconds
/** Time given to SystemUI to bind the tile service and read its unbound state. */
internal val COMPONENT_UNBOUND_UPDATE_DELAY: Duration = 1.seconds

private const val TAG = "QSTileComponentsSync"
