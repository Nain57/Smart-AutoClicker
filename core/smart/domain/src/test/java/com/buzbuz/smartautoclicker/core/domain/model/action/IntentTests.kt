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
package com.buzbuz.smartautoclicker.core.domain.model.action

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentExtra
import com.buzbuz.smartautoclicker.core.domain.model.action.intent.IntentTarget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the [Intent] action. */
class IntentTests {

    private companion object {
        private val APP_TARGETS = IntentTarget.entries.filter { it.app != null }
        private val OTHER_TARGETS = IntentTarget.entries.filter { it.app == null }
    }

    @Test
    fun target_app() {
        assertEquals(ThirdPartyApp.TASKER, IntentTarget.TASKER.app)
        assertEquals(ThirdPartyApp.MACRODROID, IntentTarget.MACRODROID.app)
        assertNull(IntentTarget.START_APP.app)
        assertNull(IntentTarget.RAW.app)
    }

    @Test
    fun target_oneForEachThirdPartyApp() {
        assertEquals(ThirdPartyApp.entries, APP_TARGETS.map { it.app })
    }

    @Test
    fun isComplete_app_messageOnly() = APP_TARGETS.forEach { target ->
        assertTrue(intent(target, appMessage = "message").isComplete())
    }

    @Test
    fun isComplete_app_withoutMessage() = APP_TARGETS.forEach { target ->
        assertFalse(intent(target, appMessage = null, intentAction = "action", flags = 0).isComplete())
        assertFalse(intent(target, appMessage = "", intentAction = "action", flags = 0).isComplete())
    }

    @Test
    fun isComplete_app_incompleteExtra() = APP_TARGETS.forEach { target ->
        assertFalse(intent(target, appMessage = "message", extras = listOf(extra(key = null))).isComplete())
        assertTrue(intent(target, appMessage = "message", extras = listOf(extra(key = "key"))).isComplete())
    }

    @Test
    fun isComplete_other_actionAndFlags() = OTHER_TARGETS.forEach { target ->
        assertTrue(intent(target, intentAction = "action", flags = 0).isComplete())
        assertFalse(intent(target, intentAction = null, flags = 0).isComplete())
        assertFalse(intent(target, intentAction = "action", flags = null).isComplete())
        assertFalse(intent(target, appMessage = "message").isComplete())
    }

    @Test
    fun isComplete_other_incompleteExtra() = OTHER_TARGETS.forEach { target ->
        assertFalse(intent(target, intentAction = "action", flags = 0, extras = listOf(extra(key = null))).isComplete())
        assertTrue(intent(target, intentAction = "action", flags = 0, extras = listOf(extra(key = "key"))).isComplete())
    }

    @Test
    fun isComplete_withoutName() = IntentTarget.entries.forEach { target ->
        val intent = intent(target, appMessage = "message", intentAction = "action", flags = 0)

        assertTrue(intent.isComplete())
        assertFalse(intent.copy(name = null).isComplete())
    }

    @Test
    fun hashCodeNoIds_sameForOtherIds() {
        val intent = intent(IntentTarget.TASKER, appMessage = "message")

        assertEquals(
            intent.hashCodeNoIds(),
            intent.copy(id = Identifier(databaseId = 8L), eventId = Identifier(databaseId = 9L)).hashCodeNoIds(),
        )
    }

    @Test
    fun hashCodeNoIds_differentForOtherTargetOrMessage() {
        val intent = intent(IntentTarget.TASKER, appMessage = "message")

        assertNotEquals(intent.hashCodeNoIds(), intent.copy(target = IntentTarget.MACRODROID).hashCodeNoIds())
        assertNotEquals(intent.hashCodeNoIds(), intent.copy(appMessage = "other").hashCodeNoIds())
        assertNotEquals(intent.hashCodeNoIds(), intent.copy(appMessage = null).hashCodeNoIds())
    }

    private fun intent(
        target: IntentTarget,
        appMessage: String? = null,
        intentAction: String? = null,
        flags: Int? = null,
        extras: List<IntentExtra<out Any>>? = null,
    ) = Intent(
        id = Identifier(databaseId = 1L),
        eventId = Identifier(databaseId = 2L),
        name = "Intent",
        priority = 0,
        target = target,
        isBroadcast = false,
        intentAction = intentAction,
        flags = flags,
        extras = extras,
        appMessage = appMessage,
    )

    private fun extra(key: String?) = IntentExtra<Any>(
        id = Identifier(databaseId = 3L),
        actionId = Identifier(databaseId = 1L),
        key = key,
        value = "value",
    )
}
