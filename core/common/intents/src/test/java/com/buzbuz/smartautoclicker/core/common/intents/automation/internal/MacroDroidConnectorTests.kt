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
package com.buzbuz.smartautoclicker.core.common.intents.automation.internal

import android.content.Context
import android.os.Build

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationApp
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Tests the [MacroDroidConnector], and through it the default behavior of [BroadcastAutomationConnector]. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class MacroDroidConnectorTests {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val connector = MacroDroidConnector(context, UnconfinedTestDispatcher())

    @Test
    fun `app`() {
        assertEquals(AutomationApp.MACRODROID, connector.app)
    }

    @Test
    fun `intent is an implicit klickr event`() {
        val intent = connector.createIntent("MY_EVENT")

        assertEquals("com.buzbuz.smartautoclicker.event.MY_EVENT", intent.action)
        assertNull(intent.`package`)
        assertNull(intent.component)
        assertNull(intent.data)
        assertNull(intent.extras)
    }

    @Test
    fun `intent extras keep their type`() {
        val intent = connector.createIntent(
            message = "MY_EVENT",
            extras = mapOf(
                "byte" to 1.toByte(),
                "boolean" to true,
                "char" to 'c',
                "double" to 1.5,
                "int" to 42,
                "float" to 2.5f,
                "short" to 3.toShort(),
                "My string" to "value",
            ),
        )

        assertEquals(8, intent.extras?.size())
        assertEquals(1.toByte(), intent.getByteExtra("byte", 0))
        assertTrue(intent.getBooleanExtra("boolean", false))
        assertEquals('c', intent.getCharExtra("char", 'a'))
        assertEquals(1.5, intent.getDoubleExtra("double", 0.0), 0.0)
        assertEquals(42, intent.getIntExtra("int", 0))
        assertEquals(2.5f, intent.getFloatExtra("float", 0f))
        assertEquals(3.toShort(), intent.getShortExtra("short", 0))
        assertEquals("value", intent.getStringExtra("My string"))
    }

    @Test
    fun `intent extra with an unsupported type is ignored`() {
        val intent = connector.createIntent("MY_EVENT", mapOf("list" to listOf("a"), "int" to 1))

        assertEquals(setOf("int"), intent.extras?.keySet())
    }

    @Test
    fun `extra keys are kept as is`() {
        assertNull(connector.getExtraNames(listOf("My string")))
    }

    @Test
    fun `reception action is the sent one`() {
        assertEquals("com.buzbuz.smartautoclicker.event.MY_EVENT", connector.getReceptionAction("MY_EVENT"))
        assertEquals(connector.createIntent("MY_EVENT").action, connector.getReceptionAction("MY_EVENT"))
    }

    @Test
    fun `valid event names`() = VALID_EVENT_NAMES.forEach { name ->
        assertTrue("$name should be valid", connector.isValidForSending(name))
        assertTrue("$name should be valid", connector.isValidForReception(name))
    }

    @Test
    fun `invalid event names`() = INVALID_EVENT_NAMES.forEach { name ->
        assertFalse("$name should be invalid", connector.isValidForSending(name))
        assertFalse("$name should be invalid", connector.isValidForReception(name))
    }

    @Test
    fun `status when not installed`() = runTest {
        assertEquals(AutomationAppStatus.NotInstalled(MACRODROID_PACKAGE), connector.getStatus())
    }

    @Test
    fun `status when disabled`() = runTest {
        context.installPackage(MACRODROID_PACKAGE, isEnabled = false)

        assertEquals(AutomationAppStatus.NotInstalled(MACRODROID_PACKAGE), connector.getStatus())
    }

    @Test
    fun `status when installed`() = runTest {
        context.installPackage(MACRODROID_PACKAGE)

        assertEquals(AutomationAppStatus.Ready, connector.getStatus())
    }

    @Test
    fun `installed package`() {
        assertNull(connector.getInstalledPackage())

        context.installPackage(MACRODROID_PACKAGE, isEnabled = false)
        assertNull(connector.getInstalledPackage())

        context.installPackage(MACRODROID_PACKAGE)
        assertEquals(MACRODROID_PACKAGE, connector.getInstalledPackage())
    }

    @Test
    fun `messages can only be typed`() = runTest {
        context.installPackage(MACRODROID_PACKAGE)

        assertNull(connector.getAvailableMessages())
    }
}

private const val MACRODROID_PACKAGE = "com.arlosoft.macrodroid"
