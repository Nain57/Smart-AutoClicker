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
package com.buzbuz.smartautoclicker.core.common.qstile.data

import android.content.Context
import android.util.Log

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile

import com.buzbuz.smartautoclicker.core.base.PreferencesDataStore
import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores the [TileBinding]s, with one set of keys per slot. Any slot number can be stored: the slot count is checked
 * by the repository.
 */
@Singleton
internal class TileBindingsDataSource @Inject constructor(
    @ApplicationContext context: Context,
    @Dispatcher(IO) ioDispatcher: CoroutineDispatcher,
) {

    private val dataStore: PreferencesDataStore =
        PreferencesDataStore(context, ioDispatcher, PREFERENCES_FILE_NAME)

    init {
        CoroutineScope(ioDispatcher + SupervisorJob()).launch {
            deleteLegacyTileFile(context)
        }
    }

    /** All stored bindings, sorted by slot. */
    val bindings: Flow<List<TileBinding>> = dataStore.data
        .map { preferences -> preferences.getBindings() }
        .distinctUntilChanged()

    /** Bind [binding] to its slot, replacing the slot content and removing any other slot bound to the same scenario. */
    suspend fun bind(binding: TileBinding) {
        dataStore.edit { preferences ->
            preferences.getBindings()
                .filter { it.slot != binding.slot && it.isScenario(binding.scenarioId, binding.isSmart) }
                .forEach { preferences.removeSlot(it.slot) }

            preferences.putBinding(binding)
        }
    }

    suspend fun unbindSlot(slot: Int) {
        dataStore.edit { preferences -> preferences.removeSlot(slot) }
    }

    suspend fun unbindScenario(scenarioId: Long, isSmart: Boolean) {
        dataStore.edit { preferences ->
            preferences.getBindings()
                .filter { it.isScenario(scenarioId, isSmart) }
                .forEach { preferences.removeSlot(it.slot) }
        }
    }

    private fun deleteLegacyTileFile(context: Context) {
        val legacyFile = context.preferencesDataStoreFile(LEGACY_PREFERENCES_FILE_NAME)
        if (!legacyFile.exists()) return

        Log.i(TAG, "Deleting legacy tile preferences file")
        if (!legacyFile.delete()) Log.w(TAG, "Can't delete legacy tile preferences file")
    }
}

private fun Preferences.getBindings(): List<TileBinding> =
    asMap().keys
        .mapNotNull { key -> SLOT_SCENARIO_ID_KEY_REGEX.matchEntire(key.name)?.groupValues?.get(1)?.toIntOrNull() }
        .mapNotNull { slot -> getBinding(slot) }
        .sortedBy { it.slot }

private fun Preferences.getBinding(slot: Int): TileBinding? {
    val scenarioId = get(keyScenarioDbId(slot)) ?: return null
    val isSmart = get(keyIsSmart(slot)) ?: return null
    val autoStart = get(keyAutoStart(slot)) ?: false

    return TileBinding(
        slot = slot,
        scenarioId = scenarioId,
        isSmart = isSmart,
        autoStart = autoStart,
        hideOverlay = autoStart && (get(keyHideOverlay(slot)) ?: false),
    )
}

private fun MutablePreferences.putBinding(binding: TileBinding) {
    set(keyScenarioDbId(binding.slot), binding.scenarioId)
    set(keyIsSmart(binding.slot), binding.isSmart)
    set(keyAutoStart(binding.slot), binding.autoStart)
    set(keyHideOverlay(binding.slot), binding.autoStart && binding.hideOverlay)
}

private fun MutablePreferences.removeSlot(slot: Int) {
    remove(keyScenarioDbId(slot))
    remove(keyIsSmart(slot))
    remove(keyAutoStart(slot))
    remove(keyHideOverlay(slot))
}

private fun TileBinding.isScenario(id: Long, smart: Boolean): Boolean =
    scenarioId == id && isSmart == smart

private fun keyScenarioDbId(slot: Int): Preferences.Key<Long> = longPreferencesKey("slot${slot}_scenarioDbId")
private fun keyIsSmart(slot: Int): Preferences.Key<Boolean> = booleanPreferencesKey("slot${slot}_isSmart")
private fun keyAutoStart(slot: Int): Preferences.Key<Boolean> = booleanPreferencesKey("slot${slot}_autoStart")
private fun keyHideOverlay(slot: Int): Preferences.Key<Boolean> = booleanPreferencesKey("slot${slot}_hideOverlay")

private val SLOT_SCENARIO_ID_KEY_REGEX = Regex("""slot(\d+)_scenarioDbId""")

internal const val PREFERENCES_FILE_NAME = "qsTiles"
/** File of the single tile of previous versions, dropped without migration. */
internal const val LEGACY_PREFERENCES_FILE_NAME = "qsTile"

private const val TAG = "TileBindingsDataSource"
