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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ThirdPartyAppTextsTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun `all apps have all their texts`() {
        ThirdPartyApp.entries.forEach { app ->
            val texts = app.getTexts()

            val textsRes = listOfNotNull(
                texts.nameRes,
                texts.sending.descriptionRes,
                texts.sending.messageLabelRes,
                texts.sending.messageRuleRes,
                texts.sending.actionInstructionRes,
                texts.sending.extrasDescriptionRes,
                texts.reception.descriptionRes,
                texts.reception.messageLabelRes,
                texts.reception.messageRuleRes,
                texts.reception.actionInstructionRes,
                texts.reception.extrasDescriptionRes,
            )
            textsRes.forEach { textRes -> assertTrue("$app", context.getString(textRes).isNotBlank()) }
        }
    }

    @Test
    fun `apps have different names`() {
        val names = ThirdPartyApp.entries.map { app -> context.getString(app.getTexts().nameRes) }

        assertEquals(names.distinct(), names)
    }
}
