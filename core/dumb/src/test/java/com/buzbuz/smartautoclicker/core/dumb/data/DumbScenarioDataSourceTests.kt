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
package com.buzbuz.smartautoclicker.core.dumb.data

import android.content.Context
import android.os.Build

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbDatabase
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbScenarioDataSourceTests {

    private lateinit var database: DumbDatabase
    private lateinit var dataSource: DumbScenarioDataSource

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), DumbDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dataSource = DumbScenarioDataSource(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun renameDumbScenario_onlyNameChanged() = runTest {
        dataSource.addDumbScenario(newDumbScenario(tempId = 1L, name = "Scenario"))
        dataSource.addDumbScenario(newDumbScenario(tempId = 2L, name = "Other"))
        val scenarioDbId = dataSource.getAllDumbScenarios.first().first { it.name == "Scenario" }.id.databaseId
        dataSource.markAsUsed(scenarioDbId)
        val initialScenario = dataSource.getDumbScenario(scenarioDbId)!!

        dataSource.renameDumbScenario(scenarioDbId, "Renamed")

        assertEquals(1, initialScenario.dumbActions.size)
        assertEquals(initialScenario.copy(name = "Renamed"), dataSource.getDumbScenario(scenarioDbId))
        assertEquals(listOf("Other", "Renamed"), dataSource.getAllDumbScenarios.first().map { it.name })
    }

    private fun newDumbScenario(tempId: Long, name: String): DumbScenario {
        val scenarioId = Identifier(tempId = tempId)
        return DumbScenario(
            id = scenarioId,
            name = name,
            dumbActions = listOf(
                DumbAction.DumbPause(
                    id = Identifier(tempId = tempId),
                    scenarioId = scenarioId,
                    name = "Pause",
                    priority = 0,
                    pauseDurationMs = 50,
                )
            ),
            repeatCount = 1,
            isRepeatInfinite = false,
            maxDurationMin = 1,
            isDurationInfinite = true,
            randomize = false,
        )
    }
}
