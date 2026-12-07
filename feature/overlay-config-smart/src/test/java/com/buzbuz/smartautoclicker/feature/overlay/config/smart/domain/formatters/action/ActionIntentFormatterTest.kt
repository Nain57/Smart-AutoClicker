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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action

import android.content.ComponentName
import android.content.Context
import android.content.Intent as AndroidIntent
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.application.AndroidApplicationInfo
import com.buzbuz.smartautoclicker.core.domain.model.action.Intent
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getTexts
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestAndroidApplicationsRepository

import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ActionIntentFormatterTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val applicationsRepository = TestAndroidApplicationsRepository()

    @Test
    fun `third party app intent is described with its app and message`() {
        IntentTarget.entries.forEach { target ->
            val app = target.app ?: return@forEach

            assertEquals(
                "${context.getString(app.getTexts().nameRes)} · Morning routine",
                intent(target, appMessage = "Morning routine")
                    .getDescription(context, applicationsRepository, inError = false),
            )
        }
    }

    @Test
    fun `custom intent is described with its action`() {
        assertEquals(
            context.getString(R.string.item_intent_details, "ACTION"),
            intent(IntentTarget.RAW, intentAction = "com.example.ACTION")
                .getDescription(context, applicationsRepository, inError = false),
        )
    }

    @Test
    fun `start activity intent is described with the application of its component`() {
        applicationsRepository.testApplications = listOf(AndroidApplicationInfo(COMPONENT_NAME, "Example", mockk()))

        assertEquals(
            context.getString(R.string.item_intent_details_start_activity, "Example"),
            intent(
                target = IntentTarget.RAW,
                intentAction = AndroidIntent.ACTION_MAIN,
                isBroadcast = false,
                componentName = COMPONENT_NAME,
            ).getDescription(context, applicationsRepository, inError = false),
        )
    }

    @Test
    fun `intent in error is described with the error`() {
        IntentTarget.entries.forEach { target ->
            assertEquals(
                context.getString(R.string.item_error_action_invalid_generic),
                intent(target).getDescription(context, applicationsRepository, inError = true),
            )
        }
    }

    private fun intent(
        target: IntentTarget,
        intentAction: String? = null,
        appMessage: String? = null,
        isBroadcast: Boolean = true,
        componentName: ComponentName? = null,
    ) = Intent(
        id = Identifier(id = 1L),
        eventId = Identifier(id = 2L),
        name = "Intent",
        priority = 0,
        target = target,
        isBroadcast = isBroadcast,
        intentAction = intentAction,
        appMessage = appMessage,
        componentName = componentName,
    )
}

private val COMPONENT_NAME = ComponentName("com.example.app", "com.example.app.MainActivity")
