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
package com.buzbuz.smartautoclicker.core.common.qstile.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.Main
import com.buzbuz.smartautoclicker.core.base.extensions.startActivityAndCollapseCompat
import com.buzbuz.smartautoclicker.core.common.navigation.navigator.QSTileNavigator
import com.buzbuz.smartautoclicker.core.common.qstile.R
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileSlotState
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileSlotState.UnavailableReason

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

import javax.inject.Inject

/**
 * The Quick Settings tile of a slot. Each slot is a concrete `@AndroidEntryPoint` subclass declared in the tile
 * feature, disabled in its manifest: [com.buzbuz.smartautoclicker.core.common.qstile.QSTileComponentsSync] enables it
 * while a scenario is bound to the slot.
 */
abstract class BaseQSTileService(private val slot: Int) : TileService() {

    companion object {

        /**
         * Depending on the device, the tile service might not be started and thus, can't collect the slot state.
         * Request an update of the tile to the system, which will start the service temporarily, call
         * [onStartListening] and update the tile.
         */
        fun requestTileUpdate(context: Context, componentName: ComponentName) {
            try {
                requestListeningState(context, componentName)
            } catch (ex: IllegalArgumentException) {
                Log.e(TAG, "Can't request tile update for $componentName, system is denying it", ex)
            }
        }
    }

    @Inject lateinit var qsTileRepository: QSTileRepository
    @Inject lateinit var qsTileNavigator: QSTileNavigator
    @Inject @Dispatcher(Main) lateinit var mainDispatcher: CoroutineDispatcher

    private var mainCoroutineScope: CoroutineScope? = null
    private var isListening: Boolean = false

    override fun onCreate() {
        super.onCreate()

        // On some devices, the service is long lived (normal Android implementation): collect the state to receive
        // the updates while in this state.
        mainCoroutineScope = CoroutineScope(SupervisorJob() + mainDispatcher).apply {
            launch { qsTileRepository.slotState(slot).collect(::updateTile) }
        }
    }

    override fun onTileAdded() {
        // An active tile is only updated on request: without it, a tile added from the editor shows the manifest label.
        requestTileUpdate(this, ComponentName(this, this::class.java))
    }

    override fun onStartListening() {
        isListening = true
        updateTile(qsTileRepository.slotState(slot).value)
    }

    override fun onStopListening() {
        isListening = false
    }

    override fun onClick() {
        val state = qsTileRepository.slotState(slot).value
        Log.i(TAG, "onClick on slot $slot, state $state")

        when (state) {
            is TileSlotState.Running -> qsTileRepository.stopScenarios()
            is TileSlotState.Ready -> startLauncherActivity()
            is TileSlotState.Unavailable,
            TileSlotState.Unbound -> Unit
        }
    }

    override fun onDestroy() {
        mainCoroutineScope?.cancel()
        mainCoroutineScope = null

        super.onDestroy()
    }

    private fun startLauncherActivity() {
        val startActivity = {
            startActivityAndCollapseCompat(qsTileNavigator.getLauncherIntent(this, slot))
        }

        // An activity started behind the keyguard is stopped, then restarted once the device is unlocked. This
        // transition can desync the activity lifecycle with the system, so unlock the device first.
        if (isLocked) unlockAndRun { startActivity() }
        else startActivity()
    }

    private fun updateTile(slotState: TileSlotState) {
        if (!isListening) return
        val tile = qsTile ?: return

        tile.state = when (slotState) {
            is TileSlotState.Ready -> Tile.STATE_INACTIVE
            is TileSlotState.Running -> Tile.STATE_ACTIVE
            is TileSlotState.Unavailable,
            TileSlotState.Unbound -> Tile.STATE_UNAVAILABLE
        }

        val scenarioName = when (slotState) {
            is TileSlotState.Ready -> slotState.scenarioName
            is TileSlotState.Running -> slotState.scenarioName
            is TileSlotState.Unavailable -> slotState.scenarioName
            TileSlotState.Unbound -> loadManifestLabel()
        }
        if (scenarioName != null) tile.label = scenarioName

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when (slotState) {
                is TileSlotState.Ready -> getString(R.string.qs_tile_subtitle_ready)
                is TileSlotState.Running -> getString(R.string.qs_tile_subtitle_running)
                is TileSlotState.Unavailable -> when (slotState.reason) {
                    UnavailableReason.OTHER_SCENARIO_RUNNING ->
                        getString(R.string.qs_tile_subtitle_other_scenario_running)
                    UnavailableReason.TUTORIAL_RUNNING ->
                        getString(R.string.qs_tile_subtitle_tutorial_running)
                }
                TileSlotState.Unbound -> getString(R.string.qs_tile_subtitle_unbound)
            }
        }

        tile.updateTile()
    }

    private fun loadManifestLabel(): CharSequence? =
        try {
            val componentName = ComponentName(this, this::class.java)
            val serviceInfo =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    packageManager.getServiceInfo(componentName, PackageManager.ComponentInfoFlags.of(0))
                else
                    @Suppress("DEPRECATION") packageManager.getServiceInfo(componentName, 0)

            serviceInfo.loadLabel(packageManager)
        } catch (ex: PackageManager.NameNotFoundException) {
            Log.w(TAG, "Can't load the manifest label of slot $slot", ex)
            null
        }
}

private const val TAG = "BaseQSTileService"
