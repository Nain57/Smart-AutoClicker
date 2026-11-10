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
package com.buzbuz.smartautoclicker.core.smart.debugging.data

import android.content.Context
import android.os.Build

import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.smart.debugging.debugReportOverview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import java.io.File

/** Tests for the removal of unreadable reports by [DebugReportLocalDataSource]. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DebugReportLocalDataSourceTests {

    private lateinit var context: Context
    private lateinit var overviewFile: File
    private lateinit var messagesFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        overviewFile = File(context.cacheDir, "DebugReportOverview.pb")
        messagesFile = File(context.cacheDir, "DebugReportMessages.pb")
        overviewFile.delete()
        messagesFile.delete()
    }

    private fun writeReport(version: Int?) {
        messagesFile.writeBytes(byteArrayOf(1, 2, 3))
        overviewFile.outputStream().use { outputStream ->
            debugReportOverview {
                scenarioId = 1L
                frameCount = 10L
                version?.let { reportVersion = it }
            }.writeDelimitedTo(outputStream)
        }
    }

    @Test
    fun noReport_isNotAvailable() {
        assertFalse(DebugReportLocalDataSource(context).isReportAvailable.value)
    }

    @Test
    fun currentVersionReport_isKept() {
        writeReport(version = DEBUG_REPORT_VERSION)

        assertTrue(DebugReportLocalDataSource(context).isReportAvailable.value)
        assertTrue(overviewFile.exists())
        assertTrue(messagesFile.exists())
    }

    @Test
    fun unversionedReport_isRemoved() {
        writeReport(version = null)

        assertFalse(DebugReportLocalDataSource(context).isReportAvailable.value)
        assertFalse(overviewFile.exists())
        assertFalse(messagesFile.exists())
    }

    @Test
    fun otherVersionReport_isRemoved() {
        writeReport(version = DEBUG_REPORT_VERSION + 1)

        assertFalse(DebugReportLocalDataSource(context).isReportAvailable.value)
        assertFalse(overviewFile.exists())
        assertFalse(messagesFile.exists())
    }

    @Test
    fun incompleteReport_isRemoved() {
        messagesFile.writeBytes(byteArrayOf(1, 2, 3))
        overviewFile.createNewFile()

        assertFalse(DebugReportLocalDataSource(context).isReportAvailable.value)
        assertFalse(overviewFile.exists())
        assertFalse(messagesFile.exists())
    }
}
