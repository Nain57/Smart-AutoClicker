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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain

import android.content.Context
import android.os.Build

import androidx.core.content.edit

import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestAutomationRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getEventConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getIntentTargetConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.putIntentTargetConfig

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EditionDefaultValuesTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val automationRepository = TestAutomationRepository()
    private val defaultValues = EditionDefaultValues()

    @Test
    fun `first intent starts an application`() {
        assertEquals(IntentTarget.START_APP, intentTarget())
    }

    @Test
    fun `last target is used`() {
        automationRepository.connectors.values.forEach { it.testPackage = "com.example.app" }

        IntentTarget.entries.forEach { target ->
            saveTarget(target)

            assertEquals(target, context.getEventConfigPreferences().getIntentTargetConfig())
            assertEquals(target, intentTarget())
        }
    }

    @Test
    fun `last target is not used when its app is not installed`() {
        IntentTarget.entries.filter { it.app != null }.forEach { target ->
            saveTarget(target)

            assertEquals(IntentTarget.START_APP, intentTarget())
        }
    }

    @Test
    fun `unknown target is not used`() {
        saveTarget(IntentTarget.RAW)
        val preferences = context.getEventConfigPreferences()
        val targetKey = preferences.all.entries.single { it.value == IntentTarget.RAW.name }.key

        preferences.edit { putString(targetKey, "REMOVED_APP") }

        assertEquals(IntentTarget.START_APP, intentTarget())
    }

    private fun intentTarget(): IntentTarget =
        defaultValues.intentTarget(context, automationRepository)

    private fun saveTarget(target: IntentTarget) {
        context.getEventConfigPreferences().edit { putIntentTargetConfig(target) }
    }
}
