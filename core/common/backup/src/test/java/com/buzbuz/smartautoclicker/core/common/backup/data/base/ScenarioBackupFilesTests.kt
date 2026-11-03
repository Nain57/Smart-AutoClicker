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
package com.buzbuz.smartautoclicker.core.common.backup.data.base

import com.buzbuz.smartautoclicker.core.common.backup.utils.dumbScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.smartScenario

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioBackupFilesTests {

    @Test
    fun dumbScenario_backupNames() {
        val scenario = dumbScenario(id = 42L)

        assertEquals("dumb-42", scenario.backupFolderName())
        assertEquals("42.json", scenario.scenarioBackupFileName())
    }

    @Test
    fun smartScenario_backupNames() {
        val scenario = smartScenario(id = 42L)

        assertEquals("42", scenario.backupFolderName())
        assertEquals("42.json", scenario.scenarioBackupFileName())
    }

    @Test
    fun dumbScenarioRegex_matchesBackupPath() {
        val scenario = dumbScenario(id = 42L)
        val regex = DUMB_SCENARIO_BACKUP_MATCH_REGEX.toRegex()

        assertTrue("${scenario.backupFolderName()}/${scenario.scenarioBackupFileName()}".matches(regex))
    }

    @Test
    fun dumbScenarioRegex_doesNotMatchOtherFiles() {
        val regex = DUMB_SCENARIO_BACKUP_MATCH_REGEX.toRegex()

        assertFalse("42/42.json".matches(regex))
        assertFalse("dumb-42/".matches(regex))
        assertFalse("dumb-42/42.png".matches(regex))
        assertFalse("dumb-abc/42.json".matches(regex))
    }

    @Test
    fun smartScenarioRegex_matchesBackupPath() {
        val scenario = smartScenario(id = 42L)
        val regex = SMART_SCENARIO_BACKUP_MATCH_REGEX.toRegex()

        assertTrue("${scenario.backupFolderName()}/${scenario.scenarioBackupFileName()}".matches(regex))
    }

    @Test
    fun smartScenarioRegex_doesNotMatchOtherFiles() {
        val regex = SMART_SCENARIO_BACKUP_MATCH_REGEX.toRegex()

        assertFalse("dumb-42/42.json".matches(regex))
        assertFalse("42/".matches(regex))
        assertFalse("42/Condition_12.png".matches(regex))
        assertFalse("42.json".matches(regex))
    }

    @Test
    fun conditionRegex_matchesConditionFiles() {
        val regex = CONDITION_BACKUP_MATCH_REGEX.toRegex()

        assertTrue("42/Condition_123456.png".matches(regex))
        assertTrue("42/Condition_-123456.png".matches(regex))
        assertFalse("42/Condition_123456".matches(regex))
        assertFalse("42/42.json".matches(regex))
        assertFalse("42/Other_123456.png".matches(regex))
    }

    @Test
    fun legacyConditionRegex_matchesLegacyConditionFiles() {
        val regex = LEGACY_CONDITION_BACKUP_MATCH_REGEX.toRegex()

        assertTrue("42/Condition_123456".matches(regex))
        assertTrue("42/Condition_-123456".matches(regex))
        assertFalse("42/Condition_123456.png".matches(regex))
        assertFalse("42/42.json".matches(regex))
    }
}
