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
package com.buzbuz.smartautoclicker.core.settings.engine.data

import android.os.Build

import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.settings.domain.model.TileScenario

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TileScenarioDataSourceTests {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Test
    fun `tile scenario is null until set, then is the last one set`() = runTest(testDispatcher) {
        val dataSource = TileScenarioDataSource(ApplicationProvider.getApplicationContext(), testDispatcher)
        assertNull(dataSource.getTileScenario().first())

        dataSource.setTileScenario(TileScenario(id = 12L, isSmart = true))
        assertEquals(TileScenario(id = 12L, isSmart = true), dataSource.getTileScenario().first())

        dataSource.setTileScenario(TileScenario(id = 12L, isSmart = false))
        assertEquals(TileScenario(id = 12L, isSmart = false), dataSource.getTileScenario().first())
    }
}
