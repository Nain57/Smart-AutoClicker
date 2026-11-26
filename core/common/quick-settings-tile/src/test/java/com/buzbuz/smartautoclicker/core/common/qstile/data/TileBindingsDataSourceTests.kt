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
import android.os.Build

import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TileBindingsDataSourceTests {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun createDataSource(): TileBindingsDataSource =
        TileBindingsDataSource(context, testDispatcher)

    @Test
    fun `no bindings by default`() = runTest(testDispatcher) {
        assertTrue(createDataSource().bindings.first().isEmpty())
    }

    @Test
    fun `bindings are read per slot, sorted by slot`() = runTest(testDispatcher) {
        val dataSource = createDataSource()

        dataSource.bind(binding(slot = 3, scenarioId = 30, isSmart = true, autoStart = true, hideOverlay = true))
        dataSource.bind(binding(slot = 1, scenarioId = 10, isSmart = false, autoStart = true))
        dataSource.bind(binding(slot = 12, scenarioId = 120, isSmart = true))

        assertEquals(
            listOf(
                binding(slot = 1, scenarioId = 10, isSmart = false, autoStart = true),
                binding(slot = 3, scenarioId = 30, isSmart = true, autoStart = true, hideOverlay = true),
                binding(slot = 12, scenarioId = 120, isSmart = true),
            ),
            dataSource.bindings.first(),
        )
    }

    @Test
    fun `hide overlay is forced to false without auto start`() = runTest(testDispatcher) {
        val dataSource = createDataSource()

        dataSource.bind(binding(slot = 1, scenarioId = 10, isSmart = true, autoStart = false, hideOverlay = true))

        assertFalse(dataSource.bindings.first().single().hideOverlay)
    }

    @Test
    fun `bind replaces the slot content`() = runTest(testDispatcher) {
        val dataSource = createDataSource()

        dataSource.bind(binding(slot = 1, scenarioId = 10, isSmart = true, autoStart = true, hideOverlay = true))
        dataSource.bind(binding(slot = 1, scenarioId = 11, isSmart = false))

        assertEquals(listOf(binding(slot = 1, scenarioId = 11, isSmart = false)), dataSource.bindings.first())
    }

    @Test
    fun `bind removes the same scenario from the other slots`() = runTest(testDispatcher) {
        val dataSource = createDataSource()

        dataSource.bind(binding(slot = 1, scenarioId = 10, isSmart = true))
        dataSource.bind(binding(slot = 2, scenarioId = 20, isSmart = true))
        dataSource.bind(binding(slot = 3, scenarioId = 10, isSmart = true, autoStart = true))

        assertEquals(
            listOf(
                binding(slot = 2, scenarioId = 20, isSmart = true),
                binding(slot = 3, scenarioId = 10, isSmart = true, autoStart = true),
            ),
            dataSource.bindings.first(),
        )
    }

    @Test
    fun `bind keeps the scenario with the same id of the other type`() = runTest(testDispatcher) {
        val dataSource = createDataSource()

        dataSource.bind(binding(slot = 1, scenarioId = 10, isSmart = true))
        dataSource.bind(binding(slot = 2, scenarioId = 10, isSmart = false))

        assertEquals(
            listOf(binding(slot = 1, scenarioId = 10, isSmart = true), binding(slot = 2, scenarioId = 10, isSmart = false)),
            dataSource.bindings.first(),
        )
    }

    @Test
    fun `unbind slot removes only that slot`() = runTest(testDispatcher) {
        val dataSource = createDataSource()
        dataSource.bind(binding(slot = 1, scenarioId = 10, isSmart = true))
        dataSource.bind(binding(slot = 2, scenarioId = 20, isSmart = true))

        dataSource.unbindSlot(1)
        dataSource.unbindSlot(4)

        assertEquals(listOf(binding(slot = 2, scenarioId = 20, isSmart = true)), dataSource.bindings.first())
    }

    @Test
    fun `unbind scenario removes its slot only`() = runTest(testDispatcher) {
        val dataSource = createDataSource()
        dataSource.bind(binding(slot = 1, scenarioId = 10, isSmart = true))
        dataSource.bind(binding(slot = 2, scenarioId = 10, isSmart = false))

        dataSource.unbindScenario(scenarioId = 10, isSmart = true)

        assertEquals(listOf(binding(slot = 2, scenarioId = 10, isSmart = false)), dataSource.bindings.first())
    }

    @Test
    fun `legacy tile file is deleted at creation`() = runTest(testDispatcher) {
        val legacyFile = context.preferencesDataStoreFile(LEGACY_PREFERENCES_FILE_NAME)
        legacyFile.parentFile?.mkdirs()
        legacyFile.writeText("legacy")

        createDataSource()

        assertFalse(legacyFile.exists())
    }

    private fun binding(
        slot: Int,
        scenarioId: Long,
        isSmart: Boolean,
        autoStart: Boolean = false,
        hideOverlay: Boolean = false,
    ) = TileBinding(slot, scenarioId, isSmart, autoStart, hideOverlay)
}
