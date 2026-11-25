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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty

import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyApp
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.thirdparty.ThirdPartyMessage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getTexts
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.ThirdPartyAppState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestThirdPartyConnector

import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThirdPartyAppUiStateTest {

    private val notInstalled = ThirdPartyAppStatus.NotInstalled("com.example.app")
    private val missingPermission = ThirdPartyAppStatus.MissingPermission(mockk())
    private val externalAccessDisabled = ThirdPartyAppStatus.ExternalAccessDisabled(mockk())

    @Test
    fun `state has the texts of its direction`() {
        ThirdPartyApp.entries.forEach { app ->
            val connector = TestThirdPartyConnector(app)

            assertEquals(app.getTexts().sending, connector.toSendingUiState("event", null).texts)
            assertEquals(app.getTexts().reception, connector.toReceptionUiState("event", null).texts)
            assertEquals(app.getTexts().nameRes, connector.toSendingUiState("event", null).nameRes)
        }
    }

    @Test
    fun `all problems are displayed for sending`() {
        listOf(notInstalled, missingPermission, externalAccessDisabled).forEach { status ->
            assertEquals(status, TestThirdPartyConnector(APP).toSendingUiState("event", state(status)).problem)
        }
    }

    @Test
    fun `only a missing app is a problem for reception`() {
        val connector = TestThirdPartyConnector(APP)

        assertEquals(notInstalled, connector.toReceptionUiState("event", state(notInstalled)).problem)
        assertNull(connector.toReceptionUiState("event", state(missingPermission)).problem)
        assertNull(connector.toReceptionUiState("event", state(externalAccessDisabled)).problem)
    }

    @Test
    fun `there is no problem when the app is ready or unknown`() {
        val connector = TestThirdPartyConnector(APP)

        assertNull(connector.toSendingUiState("event", state(ThirdPartyAppStatus.Ready)).problem)
        assertNull(connector.toReceptionUiState("event", state(ThirdPartyAppStatus.Ready)).problem)
        assertNull(connector.toSendingUiState("event", state = null).problem)
        assertNull(connector.toReceptionUiState("event", state = null).problem)
    }

    @Test
    fun `invalid message is in error and has no action`() {
        listOf(null, "", "door open").forEach { message ->
            ThirdPartyApp.entries.map(::TestThirdPartyConnector).forEach { connector ->
                listOf(
                    connector.toSendingUiState(message, state = null),
                    connector.toReceptionUiState(message, state = null),
                ).forEach { uiState ->
                    assertEquals(message.orEmpty(), uiState.message)
                    assertTrue(uiState.messageError)
                    assertNull(uiState.klickrAction)
                }
            }
        }
    }

    @Test
    fun `valid message has an action when it must be set in the app`() {
        ThirdPartyApp.entries.map(::TestThirdPartyConnector).forEach { connector ->
            listOf(
                connector.toSendingUiState("door_open", state = null),
                connector.toReceptionUiState("door_open", state = null),
            ).forEach { uiState ->
                assertFalse(uiState.messageError)
                assertEquals(
                    if (uiState.texts.actionStepsRes.isNotEmpty()) "com.test.receive.door_open" else null,
                    uiState.klickrAction,
                )
            }
        }
    }

    @Test
    fun `messages are grouped, the ones without group are first`() {
        val state = ThirdPartyAppState(
            status = ThirdPartyAppStatus.Ready,
            icon = null,
            messages = listOf(
                ThirdPartyMessage("Morning routine", "Home"),
                ThirdPartyMessage("Alone", null),
                ThirdPartyMessage("Silent mode", "Work"),
                ThirdPartyMessage("Night mode", "Home"),
            ),
        )

        assertEquals(
            listOf(
                ThirdPartyMessageGroup(null, listOf("Alone")),
                ThirdPartyMessageGroup("Home", listOf("Morning routine", "Night mode")),
                ThirdPartyMessageGroup("Work", listOf("Silent mode")),
            ),
            TestThirdPartyConnector(APP).toSendingUiState("event", state).messageGroups,
        )
    }

    @Test
    fun `used messages can be picked when the app has none`() {
        val connector = TestThirdPartyConnector(APP)
        val usedMessages = listOf("door_close", "door_open")
        val expected = listOf(ThirdPartyMessageGroup(null, usedMessages))

        assertEquals(expected, connector.toSendingUiState("event", state = null, usedMessages).messageGroups)
        assertEquals(expected, connector.toReceptionUiState("event", state = null, usedMessages).messageGroups)
    }

    @Test
    fun `messages of the app replace the used ones for sending`() {
        val state = ThirdPartyAppState(ThirdPartyAppStatus.Ready, null, listOf(ThirdPartyMessage("Alone", null)))
        val connector = TestThirdPartyConnector(APP)

        assertEquals(
            listOf(ThirdPartyMessageGroup(null, listOf("Alone"))),
            connector.toSendingUiState("event", state, listOf("used")).messageGroups,
        )
        assertEquals(
            listOf(ThirdPartyMessageGroup(null, listOf("used"))),
            connector.toReceptionUiState("event", state, listOf("used")).messageGroups,
        )
    }

    @Test
    fun `invalid used messages can not be picked`() {
        val connector = TestThirdPartyConnector(APP)

        assertTrue(connector.toSendingUiState("event", state = null, listOf("", "door open")).messageGroups.isEmpty())
        assertTrue(connector.toReceptionUiState("event", state = null, listOf("", "door open")).messageGroups.isEmpty())
    }

    @Test
    fun `there is no message to pick when the app has none`() {
        val state = ThirdPartyAppState(ThirdPartyAppStatus.Ready, null, messages = emptyList())

        assertTrue(TestThirdPartyConnector(APP).toSendingUiState("event", state).messageGroups.isEmpty())
    }

    @Test
    fun `app can be opened when installed`() {
        val connector = TestThirdPartyConnector(APP)
        val state = ThirdPartyAppState(ThirdPartyAppStatus.Ready, packageName = "com.example.app")

        assertEquals("com.example.app", connector.toSendingUiState("event", state).installedPackage)
        assertEquals("com.example.app", connector.toReceptionUiState("event", state).installedPackage)
        assertNull(connector.toSendingUiState("event", state(notInstalled)).installedPackage)
        assertNull(connector.toReceptionUiState("event", state = null).installedPackage)
    }

    @Test
    fun `messages of the app can only be picked for sending`() {
        val state = ThirdPartyAppState(ThirdPartyAppStatus.Ready, null, listOf(ThirdPartyMessage("Alone", null)))

        assertTrue(TestThirdPartyConnector(APP).toReceptionUiState("event", state).messageGroups.isEmpty())
        assertTrue(
            TestThirdPartyConnector(APP)
                .toSendingUiState("event", state(ThirdPartyAppStatus.Ready)).messageGroups.isEmpty()
        )
    }

    private fun state(status: ThirdPartyAppStatus) =
        ThirdPartyAppState(status, icon = null)
}

private val APP = ThirdPartyApp.entries.first()
