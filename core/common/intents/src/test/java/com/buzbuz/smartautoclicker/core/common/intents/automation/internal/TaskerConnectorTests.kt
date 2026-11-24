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

import android.app.Application
import android.content.ComponentName
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.content.IntentFilter
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationApp
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationAppStatus
import com.buzbuz.smartautoclicker.core.common.intents.automation.AutomationMessage
import com.buzbuz.smartautoclicker.core.common.permissions.domain.model.PermissionTaskerRunTasks

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.coroutines.CoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TaskerConnectorTests {

    private val context: Application = ApplicationProvider.getApplicationContext()
    private val connector = TaskerConnector(context, UnconfinedTestDispatcher())

    @Test
    fun `app`() {
        assertEquals(AutomationApp.TASKER, connector.app)
    }

    @Test
    fun `intent runs the task`() {
        val intent = connector.createIntent("My Task!")

        assertEquals("net.dinglisch.android.tasker.ACTION_TASK", intent.action)
        assertEquals("My Task!", intent.getStringExtra("task_name"))
        assertEquals("1.1", intent.getStringExtra("version_number"))
        assertEquals("id", intent.data?.scheme)
        assertTrue(intent.data?.schemeSpecificPart?.toLongOrNull() != null)
        assertNull(intent.`package`)
        assertNull(intent.component)
        assertEquals(setOf("task_name", "version_number"), intent.extras?.keySet())
    }

    @Test
    fun `intents have their own id`() {
        assertNotEquals(connector.createIntent("Task").data, connector.createIntent("Task").data)
    }

    @Test
    fun `extras are string variables`() {
        val intent = connector.createIntent(
            message = "Task",
            extras = mapOf(
                "byte" to 1.toByte(),
                "boolean" to true,
                "char" to 'c',
                "double" to 1.5,
                "int" to 42,
                "float" to 2.5f,
                "short" to 3.toShort(),
                "string" to "Value",
            ),
        )

        assertEquals(
            listOf("%byte", "%boolean", "%char", "%double", "%int", "%float", "%short", "%string"),
            intent.variableNames(),
        )
        assertEquals(listOf("1", "true", "c", "1.5", "42", "2.5", "3", "Value"), intent.variableValues())
    }

    @Test
    fun `variable names are normalized`() {
        mapOf(
            "name" to "%name",
            "%name" to "%name",
            "MyName" to "%myname",
            "my name" to "%my_name",
            "my.name-1" to "%my_name_1",
            "_name_" to "%name",
            "name1" to "%name1",
            "1name" to "%1name",
            "id" to "%var_id",
            "%x" to "%var_x",
            "" to "%par1",
            "%" to "%par1",
            "__" to "%par1",
            "\u540d\u524d\u540d" to "%par1",
        ).forEach { (key, expectedName) ->
            assertEquals(
                "Invalid variable for $key",
                listOf(expectedName),
                connector.createIntent("Task", mapOf(key to "value")).variableNames(),
            )
        }
    }

    @Test
    fun `variable names are valid in any language`() {
        // Upper case I is not lower cased to i in Turkish
        val defaultLocale = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("tr"))
        try {
            assertEquals(listOf("%title"), connector.createIntent("Task", mapOf("TITLE" to 1)).variableNames())
        } finally {
            Locale.setDefault(defaultLocale)
        }
    }

    @Test
    fun `invalid names use their position`() {
        val intent = connector.createIntent("Task", mapOf("name" to 1, "%" to 2, "_" to 3))

        assertEquals(listOf("%name", "%par2", "%par3"), intent.variableNames())
        assertEquals(listOf("1", "2", "3"), intent.variableValues())
    }

    @Test
    fun `same names keep the last value`() {
        val intent = connector.createIntent("Task", mapOf("Name" to 1, "other" to 2, "name" to 3))

        assertEquals(listOf("%name", "%other"), intent.variableNames())
        assertEquals(listOf("3", "2"), intent.variableValues())
    }

    @Test
    fun `extra names are the sent ones`() {
        val keys = listOf("Name", "%", "other", "name", "id", "_")

        val names = connector.getExtraNames(keys)

        assertEquals(
            mapOf(
                "Name" to "%name",
                "%" to "%par2",
                "other" to "%other",
                "name" to "%name",
                "id" to "%var_id",
                "_" to "%par6",
            ),
            names,
        )
        assertEquals(
            names.values.distinct(),
            connector.createIntent("Task", keys.associateWith { 1 }).variableNames(),
        )
    }

    @Test
    fun `duplicated extra keys have the name of the first one`() {
        assertEquals(
            mapOf("name" to "%name", "%" to "%par2"),
            connector.getExtraNames(listOf("name", "name", "%")),
        )
    }

    @Test
    fun `no extra names without extras`() {
        assertEquals(emptyMap<String, String>(), connector.getExtraNames(emptyList()))
    }

    @Test
    fun `installed package is the one of the installed version`() {
        assertNull(connector.getInstalledPackage())

        context.installPackage("net.dinglisch.android.tasker")
        assertEquals("net.dinglisch.android.tasker", connector.getInstalledPackage())

        context.installPackage("net.dinglisch.android.taskerm")
        assertEquals("net.dinglisch.android.taskerm", connector.getInstalledPackage())
    }

    @Test
    fun `reception is a klickr event`() {
        assertEquals("${EVENT_ACTION}MY_EVENT", connector.getReceptionAction("MY_EVENT"))
    }

    @Test
    fun `any not blank task name can be sent`() {
        listOf("a", "My Task", "T\u00e2che n\u00b01", "a.b").forEach { name ->
            assertTrue("$name should be valid", connector.isValidForSending(name))
        }
        listOf("", " ").forEach { name ->
            assertFalse("$name should be invalid", connector.isValidForSending(name))
        }
    }

    @Test
    fun `only event names can be received`() {
        VALID_EVENT_NAMES.forEach { name ->
            assertTrue("$name should be valid", connector.isValidForReception(name))
        }
        INVALID_EVENT_NAMES.forEach { name ->
            assertFalse("$name should be invalid", connector.isValidForReception(name))
        }
    }

    @Test
    fun `status when not installed`() = runTest {
        assertEquals(AutomationAppStatus.NotInstalled(PLAY_STORE_PACKAGE), connector.getStatus())
    }

    @Test
    fun `status when not installed with the permission`() = runTest {
        grantPermission()

        assertEquals(AutomationAppStatus.NotInstalled(PLAY_STORE_PACKAGE), connector.getStatus())
    }

    @Test
    fun `status without permission`() = runTest {
        listOf(PLAY_STORE_PACKAGE, DIRECT_PACKAGE).forEach { packageName ->
            context.installPackage(packageName)

            assertEquals(AutomationAppStatus.MissingPermission(PermissionTaskerRunTasks()), connector.getStatus())

            shadowOf(context.packageManager).removePackage(packageName)
        }
    }

    @Test
    fun `status when ready`() = runTest {
        installTasker(preferences("enabled" to "true", "ext_access" to "true"))

        assertEquals(AutomationAppStatus.Ready, connector.getStatus())
    }

    @Test
    fun `status when ready with the direct purchase version`() = runTest {
        installTasker(preferences("enabled" to "true", "ext_access" to "true"), DIRECT_PACKAGE)

        assertEquals(AutomationAppStatus.Ready, connector.getStatus())
    }

    @Test
    fun `status without external access`() = runTest {
        installTasker(preferences("enabled" to "true", "ext_access" to "false"))

        val intent = (connector.getStatus() as AutomationAppStatus.ExternalAccessDisabled).settingsIntent

        assertEquals("net.dinglisch.android.tasker.ACTION_OPEN_PREFS", intent.action)
        assertEquals(3, intent.getIntExtra("tno", 0))
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, intent.flags)
    }

    @Test
    fun `status when disabled in tasker opens tasker`() = runTest {
        installTasker(preferences("enabled" to "false", "ext_access" to "true"))
        val launcherActivity = ComponentName(PLAY_STORE_PACKAGE, "$PLAY_STORE_PACKAGE.Main")
        shadowOf(context.packageManager).addActivityIfNotPresent(launcherActivity)
        shadowOf(context.packageManager).addIntentFilterForActivity(
            launcherActivity,
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
        )

        val intent = (connector.getStatus() as AutomationAppStatus.ExternalAccessDisabled).settingsIntent

        assertEquals(launcherActivity, intent.component)
    }

    @Test
    fun `status when disabled in tasker without launcher activity opens its preferences`() = runTest {
        installTasker(preferences("enabled" to "false", "ext_access" to "true"))

        val intent = (connector.getStatus() as AutomationAppStatus.ExternalAccessDisabled).settingsIntent

        assertEquals("net.dinglisch.android.tasker.ACTION_OPEN_PREFS", intent.action)
    }

    @Test
    fun `status is ready when the preferences are not known`() = runTest {
        installTasker(provider = null)
        assertEquals(AutomationAppStatus.Ready, connector.getStatus())

        unknownAnswers().forEach { answer ->
            installTasker(answer)
            assertEquals(AutomationAppStatus.Ready, connector.getStatus())
        }

        installTasker(preferences("enabled" to "unexpected", "ext_access" to null))
        assertEquals(AutomationAppStatus.Ready, connector.getStatus())
    }

    @Test
    fun `status uses the only known preference`() = runTest {
        installTasker(preferences("ext_access" to "FALSE"))

        assertTrue(connector.getStatus() is AutomationAppStatus.ExternalAccessDisabled)
    }

    @Test
    fun `messages are the tasks`() = runTest {
        installTasker { uri ->
            assertEquals("content://net.dinglisch.android.tasker/tasks", uri.toString())
            MatrixCursor(arrayOf("project_name", "name")).apply {
                addRow(arrayOf("Project", "Task 1"))
                addRow(arrayOf(null, "Task 2"))
                addRow(arrayOf("", "Task 3"))
                addRow(arrayOf("Project", null))
                addRow(arrayOf("Project", " "))
            }
        }

        assertEquals(
            listOf(
                AutomationMessage("Task 1", "Project"),
                AutomationMessage("Task 2"),
                AutomationMessage("Task 3"),
            ),
            connector.getAvailableMessages(),
        )
    }

    @Test
    fun `messages without project column`() = runTest {
        installTasker { MatrixCursor(arrayOf("name")).apply { addRow(arrayOf("Task")) } }

        assertEquals(listOf(AutomationMessage("Task")), connector.getAvailableMessages())
    }

    @Test
    fun `messages can only be typed when the tasks are not known`() = runTest {
        assertNull(connector.getAvailableMessages())

        unknownAnswers().forEach { answer ->
            installTasker(answer)
            assertNull(connector.getAvailableMessages())
        }
    }

    @Test
    fun `queries are done on the provided dispatcher`() = runTest {
        val dispatcher = CountingDispatcher()
        val connector = TaskerConnector(context, dispatcher)
        installTasker { null }

        connector.getStatus()
        assertEquals(1, dispatcher.dispatchCount)

        connector.getAvailableMessages()
        assertEquals(2, dispatcher.dispatchCount)
    }

    private fun Intent.variableNames(): List<String>? = getStringArrayListExtra("varNames")
    private fun Intent.variableValues(): List<String>? = getStringArrayListExtra("varValues")

    private fun grantPermission() {
        shadowOf(context).grantPermissions("net.dinglisch.android.tasker.PERMISSION_RUN_TASKS")
    }

    private fun installTasker(provider: ((Uri) -> Cursor?)?) = installTasker(provider, PLAY_STORE_PACKAGE)

    private fun installTasker(provider: ((Uri) -> Cursor?)?, packageName: String) {
        context.installPackage(packageName)
        grantPermission()
        provider ?: return

        Robolectric.buildContentProvider(FakeTaskerProvider::class.java)
            .create("net.dinglisch.android.tasker")
            .get()
            .onQuery = provider
    }

    private fun preferences(vararg values: Pair<String, String?>): (Uri) -> Cursor? = { uri ->
        assertEquals("content://net.dinglisch.android.tasker/prefs", uri.toString())
        MatrixCursor(values.map { it.first }.toTypedArray()).apply {
            addRow(values.map { it.second }.toTypedArray())
        }
    }

    /** What a provider can answer when its content can't be read. */
    private fun unknownAnswers(): List<(Uri) -> Cursor?> = listOf(
        { null },
        { throw SecurityException("Permission denied") },
        { throw IllegalStateException("Provider error") },
        { MatrixCursor(arrayOf("name", "project_name", "enabled", "ext_access")) },
        { MatrixCursor(arrayOf("unknown")).apply { addRow(arrayOf("value")) } },
    )
}

private class FakeTaskerProvider : ContentProvider() {

    var onQuery: (Uri) -> Cursor? = { null }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = onQuery(uri)

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}

private class CountingDispatcher : CoroutineDispatcher() {

    var dispatchCount: Int = 0
        private set

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        dispatchCount++
        block.run()
    }
}

private const val PLAY_STORE_PACKAGE = "net.dinglisch.android.taskerm"
private const val DIRECT_PACKAGE = "net.dinglisch.android.tasker"
