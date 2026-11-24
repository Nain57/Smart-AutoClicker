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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.automation

import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationApp
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationMessage
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getTexts
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.intent.AutomationAppState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestAutomationConnector

import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationAppUiStateTest {

    private val notInstalled = AutomationAppStatus.NotInstalled("com.example.app")
    private val missingPermission = AutomationAppStatus.MissingPermission(mockk())
    private val externalAccessDisabled = AutomationAppStatus.ExternalAccessDisabled(mockk())

    @Test
    fun `state has the texts of its direction`() {
        AutomationApp.entries.forEach { app ->
            val connector = TestAutomationConnector(app)

            assertEquals(app.getTexts().sending, connector.toSendingUiState("event", null).texts)
            assertEquals(app.getTexts().reception, connector.toReceptionUiState("event", null).texts)
            assertEquals(app.getTexts().nameRes, connector.toSendingUiState("event", null).nameRes)
        }
    }

    @Test
    fun `all problems are displayed for sending`() {
        listOf(notInstalled, missingPermission, externalAccessDisabled).forEach { status ->
            assertEquals(status, TestAutomationConnector(APP).toSendingUiState("event", state(status)).problem)
        }
    }

    @Test
    fun `only a missing app is a problem for reception`() {
        val connector = TestAutomationConnector(APP)

        assertEquals(notInstalled, connector.toReceptionUiState("event", state(notInstalled)).problem)
        assertNull(connector.toReceptionUiState("event", state(missingPermission)).problem)
        assertNull(connector.toReceptionUiState("event", state(externalAccessDisabled)).problem)
    }

    @Test
    fun `there is no problem when the app is ready or unknown`() {
        val connector = TestAutomationConnector(APP)

        assertNull(connector.toSendingUiState("event", state(AutomationAppStatus.Ready)).problem)
        assertNull(connector.toReceptionUiState("event", state(AutomationAppStatus.Ready)).problem)
        assertNull(connector.toSendingUiState("event", state = null).problem)
        assertNull(connector.toReceptionUiState("event", state = null).problem)
    }

    @Test
    fun `invalid message is in error and has no action`() {
        listOf(null, "", "door open").forEach { message ->
            AutomationApp.entries.map(::TestAutomationConnector).forEach { connector ->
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
        AutomationApp.entries.map(::TestAutomationConnector).forEach { connector ->
            listOf(
                connector.toSendingUiState("door_open", state = null),
                connector.toReceptionUiState("door_open", state = null),
            ).forEach { uiState ->
                assertFalse(uiState.messageError)
                assertEquals(
                    if (uiState.texts.actionInstructionRes != null) "com.test.receive.door_open" else null,
                    uiState.klickrAction,
                )
            }
        }
    }

    @Test
    fun `messages are grouped, the ones without group are first`() {
        val state = AutomationAppState(
            status = AutomationAppStatus.Ready,
            icon = null,
            messages = listOf(
                AutomationMessage("Morning routine", "Home"),
                AutomationMessage("Alone", null),
                AutomationMessage("Silent mode", "Work"),
                AutomationMessage("Night mode", "Home"),
            ),
        )

        assertEquals(
            listOf(
                AutomationMessageGroup(null, listOf("Alone")),
                AutomationMessageGroup("Home", listOf("Morning routine", "Night mode")),
                AutomationMessageGroup("Work", listOf("Silent mode")),
            ),
            TestAutomationConnector(APP).toSendingUiState("event", state).messageGroups,
        )
    }

    @Test
    fun `messages can only be picked for sending`() {
        val state = AutomationAppState(AutomationAppStatus.Ready, null, listOf(AutomationMessage("Alone", null)))

        assertNull(TestAutomationConnector(APP).toReceptionUiState("event", state).messageGroups)
        assertNull(
            TestAutomationConnector(APP).toSendingUiState("event", state(AutomationAppStatus.Ready)).messageGroups
        )
    }

    private fun state(status: AutomationAppStatus) =
        AutomationAppState(status, icon = null)
}

private val APP = AutomationApp.entries.first()
